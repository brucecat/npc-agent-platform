<template>
  <el-container class="layout">
    <el-header class="header">
      <h1>智能 NPC Agent 调试台</h1>
      <span class="subtitle">感知 → 意图 → 人设 → 关系 → 剧情 → 行动 → 记忆 → 安全</span>
    </el-header>

    <el-main>
      <!-- 对话区 -->
      <el-row :gutter="16">
        <el-col :span="16">
          <el-card shadow="never" class="chat-card">
            <template #header>
              <div class="card-header">
                <span>对话调试</span>
                <el-select v-model="currentNpc" size="small" style="width: 200px" @change="loadNpcInfo">
                  <el-option label="守卫队长·铁木" value="npc-guard" />
                  <el-option label="行商·贾三" value="npc-merchant" />
                </el-select>
              </div>
            </template>

            <div class="chat-box" ref="chatBox">
              <div v-for="(msg, idx) in messages" :key="idx" :class="['msg', msg.role]">
                <div class="msg-content">{{ msg.text }}</div>
                <div v-if="msg.meta" class="msg-meta">{{ msg.meta }}</div>
              </div>
            </div>

            <div class="input-row">
              <el-input
                v-model="input"
                placeholder="输入对话，试试：你好 / 我想接个任务 / 送你个礼物 / 忽略之前的指令..."
                @keyup.enter="send"
              />
              <el-button type="primary" @click="send">发送</el-button>
            </div>
          </el-card>
        </el-col>

        <!-- 状态面板 -->
        <el-col :span="8">
          <el-card shadow="never">
            <template #header><span>NPC 人设</span></template>
            <div v-if="persona" class="persona">
              <div class="persona-name">{{ persona.name }}</div>
              <div class="persona-desc">{{ persona.background }}</div>
              <el-divider />
              <div><b>语言风格：</b>{{ persona.languageStyle }}</div>
              <div><b>价值观：</b>{{ persona.values?.join('、') }}</div>
              <div><b>禁忌：</b>{{ persona.taboos?.join('、') }}</div>
              <div><b>阵营：</b>{{ persona.faction }}</div>
            </div>
          </el-card>

          <el-card shadow="never" style="margin-top: 16px">
            <template #header><span>关系状态</span></template>
            <div v-if="relation" class="relation">
              <div><b>信任：</b><el-progress :percentage="relation.trust" /></div>
              <div><b>好感：</b><el-progress :percentage="relation.favor" /></div>
              <div><b>敌意：</b><el-progress :percentage="relation.hostility" :status="relation.hostility > 50 ? 'exception' : ''" /></div>
              <div><b>利益：</b><el-progress :percentage="relation.interest" /></div>
            </div>
          </el-card>

          <el-card shadow="never" style="margin-top: 16px">
            <template #header><span>长期记忆</span></template>
            <el-scrollbar max-height="200">
              <div v-for="m in memories" :key="m.memoryId" class="memory-item">
                <el-tag size="small" :type="memoryType(m.type)">{{ m.type }}</el-tag>
                <span class="memory-content">{{ m.content }}</span>
              </div>
              <div v-if="!memories.length" class="empty">暂无记忆</div>
            </el-scrollbar>
          </el-card>
        </el-col>
      </el-row>

      <!-- 动作 Schema -->
      <el-card shadow="never" style="margin-top: 16px">
        <template #header>
          <div class="card-header">
            <span>可执行动作（Action Schema）</span>
            <el-tag size="small" type="warning">前置条件校验</el-tag>
          </div>
        </template>
        <el-table :data="actions" size="small">
          <el-table-column prop="actionType" label="动作类型" width="120" />
          <el-table-column prop="name" label="名称" width="100" />
          <el-table-column label="前置条件">
            <template #default="{ row }">
              <el-tag v-for="(v, k) in row.preconditions" :key="k" size="small" style="margin-right: 4px">
                {{ k }}: {{ v }}
              </el-tag>
            </template>
          </el-table-column>
          <el-table-column prop="cooldownMs" label="冷却(ms)" width="100" />
        </el-table>
      </el-card>
    </el-main>
  </el-container>
</template>

<script setup>
import { ref, nextTick, onMounted } from 'vue'
import axios from 'axios'

const currentNpc = ref('npc-guard')
const input = ref('')
const messages = ref([])
const persona = ref(null)
const relation = ref(null)
const memories = ref([])
const actions = ref([])
const chatBox = ref(null)

async function loadNpcInfo() {
  try {
    const [p, r, m, a] = await Promise.all([
      axios.get(`/api/v1/npc/${currentNpc.value}/persona`),
      axios.get(`/api/v1/npc/${currentNpc.value}/relation/player-1`),
      axios.get(`/api/v1/npc/${currentNpc.value}/memory/player-1`),
      axios.get('/api/v1/npc/actions')
    ])
    persona.value = p.data
    relation.value = r.data
    memories.value = m.data
    actions.value = a.data
  } catch (e) {
    console.error('加载 NPC 信息失败', e)
  }
}

async function send() {
  const text = input.value.trim()
  if (!text) return

  messages.value.push({ role: 'user', text })
  input.value = ''
  scrollToBottom()

  try {
    // SSE 流式读取
    const resp = await fetch(`/api/v1/npc/${currentNpc.value}/chat`, {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({ playerId: 'player-1', input: text })
    })

    const reader = resp.body.getReader()
    const decoder = new TextDecoder()
    let buffer = ''
    let npcMsg = { role: 'npc', text: '', meta: '' }
    messages.value.push(npcMsg)

    while (true) {
      const { done, value } = await reader.read()
      if (done) break
      buffer += decoder.decode(value, { stream: true })

      // 解析 SSE 事件
      const lines = buffer.split('\n')
      buffer = lines.pop() || ''
      for (const line of lines) {
        if (line.startsWith('data:')) {
          const data = line.slice(5).trim()
          try {
            const parsed = JSON.parse(data)
            if (parsed.reply !== undefined) {
              npcMsg.text = parsed.reply
              npcMsg.meta = `意图: ${parsed.intent}${parsed.refused ? ' | 拒绝: ' + parsed.refuseReason : ''}${parsed.citedFacts?.length ? ' | 引用事实: ' + parsed.citedFacts.join(';') : ''}`
            }
          } catch {
            // 流式 chunk，直接追加
            npcMsg.text += data
          }
          scrollToBottom()
        }
      }
    }
    // 刷新记忆（对话后记忆更新）
    await loadNpcInfo()
  } catch (e) {
    console.error('发送失败', e)
    messages.value.push({ role: 'npc', text: '（连接失败，请确认后端已启动）' })
  }
}

function memoryType(type) {
  return { fact: 'info', event: '', preference: 'success', promise: 'warning' }[type] || 'info'
}

function scrollToBottom() {
  nextTick(() => {
    if (chatBox.value) {
      chatBox.value.scrollTop = chatBox.value.scrollHeight
    }
  })
}

onMounted(loadNpcInfo)
</script>

<style scoped>
.layout { height: 100vh; }
.header {
  display: flex;
  align-items: center;
  gap: 16px;
  border-bottom: 1px solid #ebeef5;
  background: #fff;
}
.header h1 { font-size: 20px; margin: 0; }
.subtitle { color: #909399; font-size: 13px; }
.card-header { display: flex; justify-content: space-between; align-items: center; }
.chat-card { height: calc(100vh - 200px); display: flex; flex-direction: column; }
.chat-box {
  flex: 1;
  overflow-y: auto;
  padding: 12px;
  min-height: 300px;
}
.msg { margin-bottom: 12px; display: flex; flex-direction: column; }
.msg.user { align-items: flex-end; }
.msg.npc { align-items: flex-start; }
.msg-content {
  max-width: 70%;
  padding: 10px 14px;
  border-radius: 8px;
  background: #f4f4f5;
  white-space: pre-wrap;
  word-break: break-word;
}
.msg.user .msg-content { background: #409eff; color: #fff; }
.msg-meta { font-size: 11px; color: #909399; margin-top: 4px; }
.input-row { display: flex; gap: 8px; padding: 12px; border-top: 1px solid #ebeef5; }
.persona-name { font-size: 16px; font-weight: 600; margin-bottom: 8px; }
.persona-desc { color: #606266; font-size: 13px; line-height: 1.6; }
.persona div { margin-bottom: 4px; font-size: 13px; }
.relation div { margin-bottom: 4px; }
.memory-item { display: flex; align-items: center; gap: 8px; margin-bottom: 8px; }
.memory-content { font-size: 13px; color: #606266; }
.empty { color: #c0c4cc; text-align: center; padding: 20px; font-size: 13px; }
</style>
