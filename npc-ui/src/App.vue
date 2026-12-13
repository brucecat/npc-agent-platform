<template>
  <div class="world-app">
    <!-- 顶部导航 -->
    <header class="topbar">
      <div class="brand">
        <span class="brand-icon">❄</span>
        <span class="brand-name">霜铁城</span>
        <span class="brand-sub">王国东境 · 边境哨所世界</span>
      </div>
      <nav class="nav">
        <button :class="['nav-btn', view === 'village' && 'active']" @click="switchView('village')">村庄</button>
        <button :class="['nav-btn', view === 'world' && 'active']" @click="switchView('world')">世界</button>
        <button :class="['nav-btn', view === 'story' && 'active']" @click="switchView('story')">背景故事</button>
        <button :class="['nav-btn', view === 'admin' && 'active']" @click="switchView('admin')">NPC 管理</button>
        <button v-if="currentNpc" :class="['nav-btn', view === 'chat' && 'active']" @click="switchView('chat')">
          对话 · {{ currentNpcName }}
        </button>
      </nav>
      <div class="topbar-right">
        <el-button size="small" @click="spawnEvent">⚡ 触发世界事件</el-button>
      </div>
    </header>

    <!-- 村庄视图 -->
    <main v-if="view === 'village'" class="village-view">
      <div class="village-layout">
        <!-- 左侧：关系图谱 -->
        <div class="graph-panel">
          <div class="panel-title">卡卡利科村 · 关系图谱</div>
          <div class="graph-hint">你是<span class="hl">林克</span>，正在探索这座村庄。点击节点查看关系，向村民「打听」来揭开隐藏的关系网。</div>
          <svg class="graph-svg" viewBox="0 0 800 560" preserveAspectRatio="xMidYMid meet">
            <!-- 关系边 -->
            <g v-for="(edge, i) in graphEdges" :key="'e' + i">
              <line :x1="edge.x1" :y1="edge.y1" :x2="edge.x2" :y2="edge.y2"
                :class="'graph-edge edge-' + edge.type" />
              <text :x="(edge.x1 + edge.x2) / 2" :y="(edge.y1 + edge.y2) / 2" class="edge-label">{{ edge.label }}</text>
            </g>
            <!-- 节点 -->
            <g v-for="node in graphNodes" :key="node.id" class="graph-node" @click="selectGraphNode(node)">
              <circle :cx="node.x" :cy="node.y" :r="node.r" :class="'node-' + node.label.toLowerCase()" />
              <text :x="node.x" :y="node.y" class="node-label" text-anchor="middle" dominant-baseline="central">{{ node.name }}</text>
              <text v-if="node.label === 'Player'" :x="node.x" :y="node.y + node.r + 12" class="node-sub" text-anchor="middle">你</text>
            </g>
          </svg>
          <div class="graph-legend">
            <span class="lg-item"><i class="lg-dot l-player"></i>林克</span>
            <span class="lg-item"><i class="lg-dot l-npc"></i>村民</span>
            <span class="lg-item"><i class="lg-dot l-location"></i>地点</span>
            <span class="lg-item"><i class="lg-dot l-item"></i>道具</span>
            <span class="lg-item"><i class="lg-dot l-quest"></i>任务</span>
          </div>
        </div>

        <!-- 右侧：探索面板 -->
        <div class="explore-panel">
          <div class="panel-title">探索</div>
          <div v-if="selectedNode" class="selected-info">
            <div class="sel-name">{{ selectedNode.name }} <el-tag size="small" :type="nodeTagType(selectedNode.label)">{{ selectedNode.label }}</el-tag></div>
            <div v-if="selectedNode.properties?.description" class="sel-desc">{{ selectedNode.properties.description }}</div>
            <div v-if="selectedNode.properties?.role" class="sel-role">身份：{{ selectedNode.properties.role }}</div>
            <div v-if="selectedRelations.length" class="sel-relations">
              <div class="sel-relations-title">关系（{{ selectedRelations.length }}）</div>
              <div v-for="(r, i) in selectedRelations" :key="i" class="sel-relation-item">
                <span class="rel-type" :class="'rel-' + r.relType">{{ relLabel(r.relType) }}</span>
                <span class="rel-target">{{ r.otherName || r.otherId }}</span>
                <span v-if="r.properties?.amount" class="rel-note">· 欠 {{ r.properties.amount }}</span>
                <span v-if="r.properties?.note" class="rel-note">· {{ r.properties.note }}</span>
              </div>
            </div>
            <div v-if="selectedNode.label === 'NPC' || selectedNode.label === 'Player'" class="sel-actions">
              <el-button size="small" type="primary" @click="gossipAbout(selectedNode)">向村民打听 Ta</el-button>
              <el-button v-if="selectedNode.label === 'NPC'" size="small" type="success" @click="chatWithVillager(selectedNode)">与 Ta 对话</el-button>
            </div>
          </div>
          <div v-else class="selected-empty">点击图中的一个节点，查看它的关系和故事</div>

          <!-- 打听结果 -->
          <div v-if="gossipResult" class="gossip-result">
            <div class="panel-title" style="margin-top: 16px">打听结果</div>
            <div class="gossip-text">{{ gossipResult }}</div>
          </div>

          <!-- 林克已认识的人 -->
          <div class="panel-title" style="margin-top: 16px">林克认识的人</div>
          <div class="known-list">
            <div v-for="k in knownNpcs" :key="k.id" class="known-item">
              <span class="known-name">{{ k.name }}</span>
              <el-progress :percentage="k.favor" :stroke-width="8" class="known-favor" />
            </div>
          </div>
        </div>
      </div>
    </main>

    <!-- 世界视图 -->
    <main v-else-if="view === 'world'" class="world-view">
      <div class="world-layout">
        <!-- 左侧：世界地图 -->
        <div class="map-panel">
          <div class="panel-title">霜铁城疆域图</div>
          <svg class="world-map" viewBox="0 0 100 100" preserveAspectRatio="xMidYMid meet">
            <!-- 地形底色 -->
            <rect x="0" y="0" width="100" height="100" class="map-bg" />
            <!-- 森林区域 -->
            <ellipse cx="80" cy="28" rx="22" ry="16" class="forest" />
            <text x="80" y="28" class="map-region-label">东边森林</text>
            <!-- 矿脉 -->
            <circle cx="88" cy="16" r="4" class="mine" />
            <text x="88" y="11" class="map-region-label small">黑雾矿脉</text>

            <!-- 地点 -->
            <g v-for="loc in locations" :key="loc.locationId" class="loc-group">
              <circle :cx="loc.x" :cy="loc.y" r="3" :class="'loc loc-' + loc.type" />
              <text :x="loc.x" :y="loc.y - 4" class="loc-label">{{ loc.name }}</text>
            </g>

            <!-- NPC 标记（游走） -->
            <g v-for="npc in npcMarkers" :key="npc.npcId" class="npc-group">
              <circle :cx="npc.x" :cy="npc.y" r="2.2" class="npc-dot" />
              <text :x="npc.x" :y="npc.y + 4.5" class="npc-label">{{ npc.shortName }}</text>
            </g>
          </svg>
          <div class="map-legend">
            <span class="legend-item"><i class="dot city"></i>城市</span>
            <span class="legend-item"><i class="dot forest"></i>森林</span>
            <span class="legend-item"><i class="dot npc"></i>NPC</span>
          </div>
        </div>

        <!-- 右侧：NPC 大厅 + 事件流 -->
        <div class="right-panel">
          <!-- NPC 大厅 -->
          <div class="panel-title">霜铁城 · 人物</div>
          <div class="npc-hall">
            <div v-for="npc in npcs" :key="npc.npcId" class="npc-card" @click="selectNpc(npc)">
              <div class="npc-avatar" :class="'f-' + npc.faction">{{ npc.name.charAt(0) }}</div>
              <div class="npc-info">
                <div class="npc-name">{{ npc.name }}</div>
                <div class="npc-faction">{{ npc.faction }}</div>
                <div class="npc-bg">{{ npc.background }}</div>
              </div>
              <div class="npc-enter">对话 →</div>
            </div>
          </div>

          <!-- 事件流 -->
          <div class="panel-title" style="margin-top: 16px">世界事件</div>
          <div class="event-stream">
            <div v-for="evt in events" :key="evt.eventId" class="event-item" :class="'evt-' + evt.type">
              <div class="event-time">{{ timeLabel(evt.timestamp) }}</div>
              <div class="event-title">{{ evt.title }}</div>
              <div class="event-desc">{{ evt.description }}</div>
              <div class="event-loc">📍 {{ evt.location }}</div>
            </div>
          </div>
        </div>
      </div>

      <!-- 底部：势力 -->
      <div class="faction-row">
        <div class="panel-title">各方势力</div>
        <div class="faction-cards">
          <div v-for="f in factions" :key="f.factionId" class="faction-card">
            <div class="faction-name">{{ f.name }}</div>
            <div class="faction-motto">「{{ f.motto }}」</div>
            <div class="faction-desc">{{ f.description }}</div>
          </div>
        </div>
      </div>
    </main>

    <!-- 背景故事视图 -->
    <main v-else-if="view === 'story'" class="story-view">
      <div class="story-container">
        <div class="story-header">
          <h1 class="story-title">{{ story?.worldName || '霜铁城' }}</h1>
          <div class="story-subtitle">{{ story?.subtitle }}</div>
        </div>
        <div class="story-prologue">{{ story?.prologue }}</div>
        <div class="story-chapters">
          <div v-for="(ch, i) in story?.chapters || []" :key="i" class="chapter">
            <div class="chapter-time">{{ ch.timeLabel }}</div>
            <div class="chapter-body">
              <div class="chapter-title">{{ ch.title }}</div>
              <div class="chapter-content">{{ ch.content }}</div>
            </div>
          </div>
        </div>
      </div>
    </main>

    <!-- 对话视图 -->
    <main v-else-if="view === 'chat'" class="chat-view">
      <div class="chat-layout">
        <div class="chat-main">
          <div class="chat-head">
            <div class="npc-avatar small" :class="'f-' + (persona?.faction)">{{ currentNpcName?.charAt(0) }}</div>
            <div>
              <div class="chat-npc-name">{{ currentNpcName }}</div>
              <div class="chat-npc-title">{{ persona?.background }}</div>
            </div>
          </div>
          <div class="chat-box" ref="chatBox">
            <div v-for="(msg, idx) in messages" :key="idx" :class="['msg', msg.role]">
              <div class="msg-content">{{ msg.text }}</div>
              <div v-if="msg.meta" class="msg-meta">{{ msg.meta }}</div>
            </div>
          </div>
          <div class="input-row">
            <el-input v-model="input" placeholder="说点什么…（试试：你好 / 森林异象是怎么回事 / 我想接个任务 / 送你个礼物）"
              @keyup.enter="send" />
            <el-button type="primary" @click="send">发送</el-button>
          </div>
        </div>
        <div class="chat-side">
          <el-card shadow="never" class="side-card">
            <template #header><span>人设档案</span></template>
            <div v-if="persona">
              <div class="side-line"><b>阵营：</b>{{ persona.faction }}</div>
              <div class="side-line"><b>语言风格：</b>{{ persona.languageStyle }}</div>
              <div class="side-line"><b>价值观：</b>{{ persona.values?.join('、') }}</div>
              <div class="side-line"><b>禁忌：</b>{{ persona.taboos?.join('、') }}</div>
              <div class="side-line"><b>经历：</b>{{ persona.timeline?.join(' / ') }}</div>
            </div>
          </el-card>
          <el-card shadow="never" class="side-card">
            <template #header><span>关系状态</span></template>
            <div v-if="relation">
              <div class="side-line"><b>信任</b><el-progress :percentage="relation.trust" /></div>
              <div class="side-line"><b>好感</b><el-progress :percentage="relation.favor" /></div>
              <div class="side-line"><b>敌意</b><el-progress :percentage="relation.hostility" :status="relation.hostility > 50 ? 'exception' : ''" /></div>
              <div class="side-line"><b>兴趣</b><el-progress :percentage="relation.interest" /></div>
            </div>
          </el-card>
          <el-card shadow="never" class="side-card">
            <template #header><span>记忆</span></template>
            <div v-for="m in memories" :key="m.memoryId" class="memory-item">
              <el-tag size="small" :type="memoryType(m.type)">{{ m.type }}</el-tag>
              <span class="memory-content">{{ m.content }}</span>
            </div>
            <div v-if="!memories.length" class="empty">暂无记忆</div>
          </el-card>
        </div>
      </div>
    </main>

    <!-- NPC 管理视图 -->
    <main v-else class="admin-view">
      <div class="admin-layout">
        <!-- 左：NPC 列表 -->
        <div class="admin-left">
          <div class="panel-title">NPC 列表（{{ adminNpcs.length }}）</div>
          <el-button size="small" type="primary" style="margin-bottom: 12px" @click="newNpc">＋ 新建 NPC</el-button>
          <div class="admin-npc-list">
            <div v-for="npc in adminNpcs" :key="npc.npcId" :class="['admin-npc-item', adminEditing && adminEditing.npcId === npc.npcId && 'active']" @click="editNpc(npc)">
              <div class="admin-npc-name">{{ npc.name }}</div>
              <div class="admin-npc-id">{{ npc.npcId }}</div>
            </div>
          </div>
        </div>

        <!-- 中：人设编辑器 -->
        <div class="admin-main">
          <div v-if="adminEditing" class="editor-panel">
            <div class="panel-title">人设编辑</div>
            <el-form label-width="80px" size="small">
              <el-form-item label="NPC ID"><el-input v-model="adminEditing.npcId" :disabled="adminIsNew ? false : true" /></el-form-item>
              <el-form-item label="姓名"><el-input v-model="adminEditing.name" /></el-form-item>
              <el-form-item label="阵营"><el-input v-model="adminEditing.faction" /></el-form-item>
              <el-form-item label="背景"><el-input v-model="adminEditing.background" type="textarea" :rows="3" /></el-form-item>
              <el-form-item label="语言风格"><el-input v-model="adminEditing.languageStyle" /></el-form-item>
              <el-form-item label="价值观"><el-input v-model="adminEditing.valuesText" placeholder="逗号分隔" /></el-form-item>
              <el-form-item label="禁忌"><el-input v-model="adminEditing.taboosText" placeholder="逗号分隔" /></el-form-item>
              <el-form-item label="时间线"><el-input v-model="adminEditing.timelineText" placeholder="逗号分隔" /></el-form-item>
            </el-form>
            <div class="editor-actions">
              <el-button type="primary" size="small" @click="saveNpc">保存人设</el-button>
              <el-button type="danger" size="small" @click="deleteNpc">删除 NPC</el-button>
            </div>
          </div>
          <div v-else class="admin-empty">从左侧选择一个 NPC 进行编辑，或点击「新建 NPC」</div>
        </div>

        <!-- 右：动作 + 记忆 + 关系 -->
        <div class="admin-right">
          <!-- 动作管理 -->
          <div class="panel-title">动作（{{ adminActions.length }}）</div>
          <div class="action-list">
            <div v-for="a in adminActions" :key="a.actionType" class="action-item">
              <span class="action-name">{{ a.name }}</span>
              <span class="action-type">{{ a.actionType }}</span>
            </div>
          </div>

          <!-- 记忆管理 -->
          <div class="panel-title" style="margin-top: 16px">记忆管理</div>
          <div class="mem-toolbar">
            <el-select v-model="memFilterNpc" size="small" placeholder="筛选 NPC" clearable style="width: 100%; margin-bottom: 8px">
              <el-option v-for="n in adminNpcs" :key="n.npcId" :label="n.name" :value="n.npcId" />
            </el-select>
            <el-button size="small" type="primary" style="width: 100%" @click="showAddMemory = !showAddMemory">＋ 添加记忆</el-button>
          </div>
          <div v-if="showAddMemory" class="add-memory-form">
            <el-select v-model="newMemory.npcId" size="small" placeholder="选择 NPC" style="width: 100%; margin-bottom: 6px">
              <el-option v-for="n in adminNpcs" :key="n.npcId" :label="n.name" :value="n.npcId" />
            </el-select>
            <el-select v-model="newMemory.type" size="small" style="width: 100%; margin-bottom: 6px">
              <el-option label="事实 fact" value="fact" />
              <el-option label="事件 event" value="event" />
              <el-option label="偏好 preference" value="preference" />
              <el-option label="承诺 promise" value="promise" />
            </el-select>
            <el-input v-model="newMemory.content" size="small" type="textarea" :rows="2" placeholder="记忆内容" style="margin-bottom: 6px" />
            <div class="mem-nums">
              <span>重要度</span><el-input-number v-model="newMemory.importance" :min="0" :max="100" size="small" />
              <span>情绪</span><el-input-number v-model="newMemory.emotionIntensity" :min="0" :max="100" size="small" />
            </div>
            <el-button size="small" type="success" style="width: 100%; margin-top: 8px" @click="addMemory">确认添加</el-button>
          </div>
          <div class="mem-list">
            <div v-for="m in filteredMemories" :key="m.memoryId" class="mem-item">
              <el-tag size="small" :type="memoryType(m.type)">{{ m.type }}</el-tag>
              <div class="mem-content">{{ m.content }}</div>
              <div class="mem-meta">重要度 {{ m.importance }} · {{ m.playerId }}→{{ m.npcId }}</div>
              <el-button size="mini" type="danger" text @click="removeMemory(m)">删除</el-button>
            </div>
            <div v-if="!filteredMemories.length" class="empty">暂无记忆</div>
          </div>
        </div>
      </div>
    </main>
  </div>
</template>

<script setup>
import { ref, reactive, computed, nextTick, onMounted, onUnmounted } from 'vue'
import axios from 'axios'
import { ElMessage } from 'element-plus'

const view = ref('village')
const story = ref(null)
const locations = ref([])
const factions = ref([])
const events = ref([])
const npcs = ref([])
const currentNpc = ref(null)
const currentNpcName = ref('')
const persona = ref(null)
const relation = ref(null)
const memories = ref([])
const messages = ref([])
const input = ref('')
const chatBox = ref(null)
let eventTimer = null
let npcTimer = null

// NPC 管理台
const adminNpcs = ref([])
const adminActions = ref([])
const adminMemories = ref([])
const adminEditing = ref(null)
const adminIsNew = ref(false)
const memFilterNpc = ref('')
const showAddMemory = ref(false)
const newMemory = ref({ playerId: 'player-1', npcId: '', type: 'fact', content: '', importance: 50, emotionIntensity: 30 })

// 村庄图谱相关
const graphNodes = ref([])
const graphEdges = ref([])
const selectedNode = ref(null)
const selectedRelations = ref([])
const gossipResult = ref('')
const knownNpcs = ref([])

// NPC 在图上初始位置（游走动画用）
const npcMarkers = reactive([])
const npcHome = {
  'npc-guard': { x: 30, y: 55 },
  'npc-merchant': { x: 62, y: 68 },
  'npc-innkeeper': { x: 55, y: 62 },
  'npc-healer': { x: 34, y: 52 },
  'npc-priest': { x: 42, y: 40 },
  'npc-scout': { x: 70, y: 35 },
  'npc-fortune': { x: 48, y: 30 }
}
const npcShortName = {
  'npc-guard': '铁木', 'npc-merchant': '贾三', 'npc-innkeeper': '老烟斗',
  'npc-healer': '白芷', 'npc-priest': '洛伦', 'npc-scout': '飞羽', 'npc-fortune': '星落'
}

const shortName = (npcId) => npcShortName[npcId] || ''

async function loadWorld() {
  try {
    const [s, l, f, e, n] = await Promise.all([
      axios.get('/api/v1/world/story'),
      axios.get('/api/v1/world/locations'),
      axios.get('/api/v1/world/factions'),
      axios.get('/api/v1/world/events'),
      axios.get('/api/v1/npc/list')
    ])
    story.value = s.data
    locations.value = l.data
    factions.value = f.data
    events.value = e.data
    npcs.value = n.data
    // 初始化 NPC 游走位置
    npcMarkers.splice(0, npcMarkers.length)
    n.data.forEach(npc => {
      const home = npcHome[npc.npcId] || { x: 50, y: 50 }
      npcMarkers.push({ npcId: npc.npcId, x: home.x, y: home.y, shortName: shortName(npc.npcId) })
    })
  } catch (err) {
    console.error('加载世界失败', err)
  }
}

function switchView(v) {
  view.value = v
  if (v === 'village') loadVillage()
  if (v === 'admin') loadAdmin()
}

// ============ NPC 管理台 ============
const filteredMemories = computed(() => {
  if (!memFilterNpc.value) return adminMemories.value
  return adminMemories.value.filter(m => m.npcId === memFilterNpc.value)
})

async function loadAdmin() {
  try {
    const [n, a, m] = await Promise.all([
      axios.get('/api/v1/admin/npc'),
      axios.get('/api/v1/admin/actions'),
      axios.get('/api/v1/admin/memory/all')
    ])
    adminNpcs.value = n.data
    adminActions.value = a.data
    adminMemories.value = m.data
  } catch (err) {
    console.error('加载管理台失败', err)
  }
}

function newNpc() {
  adminIsNew.value = true
  adminEditing.value = {
    npcId: '', name: '', faction: '中立', background: '', languageStyle: '',
    valuesText: '', taboosText: '', timelineText: ''
  }
}

function editNpc(npc) {
  adminIsNew.value = false
  adminEditing.value = {
    npcId: npc.npcId,
    name: npc.name,
    faction: npc.faction,
    background: npc.background,
    languageStyle: npc.languageStyle,
    valuesText: (npc.values || []).join(','),
    taboosText: (npc.taboos || []).join(','),
    timelineText: (npc.timeline || []).join(',')
  }
}

async function saveNpc() {
  const e = adminEditing.value
  const payload = {
    npcId: e.npcId,
    name: e.name,
    faction: e.faction,
    background: e.background,
    languageStyle: e.languageStyle,
    values: e.valuesText ? e.valuesText.split(',').map(s => s.trim()).filter(Boolean) : [],
    taboos: e.taboosText ? e.taboosText.split(',').map(s => s.trim()).filter(Boolean) : [],
    timeline: e.timelineText ? e.timelineText.split(',').map(s => s.trim()).filter(Boolean) : []
  }
  await axios.post('/api/v1/admin/npc', payload)
  await loadAdmin()
  adminIsNew.value = false
  ElMessage.success('人设已保存')
}

async function deleteNpc() {
  if (!adminEditing.value?.npcId) return
  await axios.delete(`/api/v1/admin/npc/${adminEditing.value.npcId}`)
  adminEditing.value = null
  await loadAdmin()
  ElMessage.success('已删除')
}

async function addMemory() {
  const payload = { ...newMemory.value }
  if (!payload.npcId) { ElMessage.warning('请先选择 NPC'); return }
  await axios.post('/api/v1/admin/memory', payload)
  await loadAdmin()
  showAddMemory.value = false
  ElMessage.success('记忆已添加')
}

async function removeMemory(m) {
  await axios.delete(`/api/v1/admin/memory/${m.memoryId}`)
  await loadAdmin()
  ElMessage.success('记忆已删除')
}

// 关系类型中文标签
const relLabels = {
  KNOWS: '认识', FRIEND_OF: '朋友', MENTOR_OF: '师徒', CRUSH_ON: '暗恋',
  OWES: '欠债', RIVALS: '仇怨', FAMILY_OF: '家人', TRUSTS: '信任',
  ADMIRES: '仰慕', BUSINESS_WITH: '生意往来', AT: '在', HAS: '持有',
  CLUE_TO: '线索指向', NEXT: '下一步'
}
const relLabel = (t) => relLabels[t] || t

// 节点标签类型映射（供 tag 颜色）
function nodeTagType(label) {
  return { Player: 'success', NPC: 'primary', Location: 'info', Item: 'warning', Quest: 'danger' }[label] || 'info'
}

// 力导向简易布局（固定位置，按类型分层）
function layoutNodes(rawNodes, rawEdges) {
  const byId = {}
  rawNodes.forEach(n => { byId[n.id] = n })

  // 手动分配位置：林克居中，NPC 环绕，其他类型放外圈
  const positions = {}
  const npcList = rawNodes.filter(n => n.label === 'NPC')
  const player = rawNodes.find(n => n.label === 'Player')
  const locations = rawNodes.filter(n => n.label === 'Location')
  const items = rawNodes.filter(n => n.label === 'Item')
  const quests = rawNodes.filter(n => n.label === 'Quest')

  // 林克居中
  if (player) positions[player.id] = { x: 400, y: 280 }

  // NPC 环绕
  const cx = 400, cy = 280, radius = 170
  npcList.forEach((n, i) => {
    const angle = (i / npcList.length) * Math.PI * 2 - Math.PI / 2
    positions[n.id] = {
      x: cx + radius * Math.cos(angle),
      y: cy + radius * Math.sin(angle)
    }
  })

  // 地点放左侧，道具放右侧，任务放底部
  const lx = 90
  locations.forEach((n, i) => {
    positions[n.id] = { x: lx, y: 90 + i * 80 }
  })
  const ix = 710
  items.forEach((n, i) => {
    positions[n.id] = { x: ix, y: 90 + i * 80 }
  })
  const qx = 400
  quests.forEach((n, i) => {
    positions[n.id] = { x: 250 + i * 150, y: 520 }
  })

  // 未分配的其他节点放中间
  rawNodes.forEach(n => {
    if (!positions[n.id]) positions[n.id] = { x: 400, y: 280 }
  })

  const nodeRadius = (n) => {
    if (n.label === 'Player') return 22
    if (n.label === 'NPC') return 18
    return 14
  }

  const nodes = rawNodes.map(n => ({
    ...n,
    x: positions[n.id].x,
    y: positions[n.id].y,
    r: nodeRadius(n)
  }))

  const edges = rawEdges.map(e => ({
    ...e,
    x1: positions[e.source].x,
    y1: positions[e.source].y,
    x2: positions[e.target].x,
    y2: positions[e.target].y,
    label: relLabel(e.type)
  }))

  return { nodes, edges, byId }
}

async function loadVillage() {
  try {
    const resp = await axios.get('/api/v1/village/graph')
    const snap = resp.data
    const { nodes, edges, byId } = layoutNodes(snap.nodes || [], snap.edges || [])
    graphNodes.value = nodes
    graphEdges.value = edges
    // 林克认识的人
    const knowEdges = (snap.edges || []).filter(e => e.source === 'link' && e.type === 'KNOWS')
    knownNpcs.value = knowEdges.map(e => ({
      id: e.target,
      name: (byId[e.target]?.name) || e.target,
      favor: e.properties?.favor || 0
    }))
  } catch (err) {
    console.error('加载村庄图谱失败', err)
  }
}

async function selectGraphNode(node) {
  selectedNode.value = node
  selectedRelations.value = []
  gossipResult.value = ''
  if (node.label === 'NPC' || node.label === 'Player') {
    try {
      const resp = await axios.get(`/api/v1/village/npc/${node.id}/relations`)
      selectedRelations.value = resp.data || []
    } catch (err) {
      console.error('查询关系失败', err)
    }
  }
}

async function gossipAbout(node) {
  // 打听系统：让林克认识的人评价这个 NPC
  try {
    const knowEdges = graphEdges.value.filter(e => e.source === 'link' && e.type === 'KNOWS')
    if (!knowEdges.length) {
      gossipResult.value = '你还不认识任何村民，先去和大家打个招呼吧。'
      return
    }
    // 从认识的人里选一个来打听
    const informant = graphNodes.value.find(n => n.id === knowEdges[0].target)
    const informantName = informant?.name || '村民'
    // 查两人关系
    const resp = await axios.get('/api/v1/village/gossip', {
      params: { from: knowEdges[0].target, about: node.id }
    })
    const relations = resp.data.relations || []
    if (relations.length) {
      const rel = relations[0]
      const type = relLabel(rel.relType)
      gossipResult.value = `${informantName} 说：「${node.name}啊……${type}。${rel.properties?.note || ''}」`
    } else {
      gossipResult.value = `${informantName} 说：「${node.name}？不太熟，你自己去问问吧。」`
    }
  } catch (err) {
    console.error('打听失败', err)
    gossipResult.value = '打听失败了，村里似乎没人愿意开口。'
  }
}

function chatWithVillager(node) {
  // 复用现有对话：把村庄 NPC 映射到对话视图
  currentNpc.value = node.id
  currentNpcName.value = node.name
  persona.value = {
    name: node.name,
    background: node.properties?.description || '',
    faction: node.properties?.role || '中立',
    languageStyle: node.properties?.style || '',
    values: [],
    taboos: [],
    timeline: []
  }
  messages.value = []
  memories.value = []
  relation.value = null
  switchView('chat')
}

function selectNpc(npc) {
  currentNpc.value = npc.npcId
  currentNpcName.value = npc.name
  messages.value = []
  loadNpcInfo()
  switchView('chat')
}

async function loadNpcInfo() {
  if (!currentNpc.value) return
  try {
    const [p, r, m] = await Promise.all([
      axios.get(`/api/v1/npc/${currentNpc.value}/persona`),
      axios.get(`/api/v1/npc/${currentNpc.value}/relation/player-1`),
      axios.get(`/api/v1/npc/${currentNpc.value}/memory/player-1`)
    ])
    persona.value = p.data
    relation.value = r.data
    memories.value = m.data
  } catch (err) {
    console.error('加载 NPC 信息失败', err)
  }
}

async function send() {
  const text = input.value.trim()
  if (!text) return
  messages.value.push({ role: 'user', text })
  input.value = ''
  scrollToBottom()
  try {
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
      const lines = buffer.split('\n')
      buffer = lines.pop() || ''
      for (const line of lines) {
        if (line.startsWith('data:')) {
          const data = line.slice(5).trim()
          try {
            const parsed = JSON.parse(data)
            if (parsed.reply !== undefined) {
              npcMsg.text = parsed.reply
              npcMsg.meta = `意图: ${parsed.intent}${parsed.refused ? ' | 拒绝: ' + parsed.refuseReason : ''}${parsed.citedFacts?.length ? ' | 引用: ' + parsed.citedFacts.join(';') : ''}`
            }
          } catch {
            npcMsg.text += data
          }
          scrollToBottom()
        }
      }
    }
    await loadNpcInfo()
  } catch (err) {
    console.error('发送失败', err)
    messages.value.push({ role: 'npc', text: '（连接失败，请确认后端已启动）' })
  }
}

async function spawnEvent() {
  try {
    await axios.post('/api/v1/world/event/spawn')
    const e = await axios.get('/api/v1/world/events')
    events.value = e.data
  } catch (err) {
    console.error('触发事件失败', err)
  }
}

function memoryType(type) {
  return { fact: 'info', event: '', preference: 'success', promise: 'warning' }[type] || 'info'
}

function timeLabel(ts) {
  if (!ts) return ''
  const d = new Date(ts)
  return d.toLocaleTimeString('zh-CN', { hour: '2-digit', minute: '2-digit' })
}

function scrollToBottom() {
  nextTick(() => {
    if (chatBox.value) chatBox.value.scrollTop = chatBox.value.scrollHeight
  })
}

// NPC 游走动画
function animateNpcs() {
  npcMarkers.forEach(m => {
    const home = npcHome[m.npcId] || { x: 50, y: 50 }
    m.x = home.x + Math.sin(Date.now() / 3000 + m.npcId.length) * 4
    m.y = home.y + Math.cos(Date.now() / 4000 + m.npcId.length) * 3
  })
}

onMounted(() => {
  loadWorld()
  loadVillage()
  eventTimer = setInterval(async () => {
    try {
      const e = await axios.get('/api/v1/world/events')
      events.value = e.data
    } catch {}
  }, 8000)
  npcTimer = setInterval(animateNpcs, 300)
})

onUnmounted(() => {
  clearInterval(eventTimer)
  clearInterval(npcTimer)
})
</script>

<style scoped>
.world-app { min-height: 100vh; background: #f5f6f8; }
.topbar {
  display: flex; align-items: center; justify-content: space-between;
  padding: 0 24px; height: 60px; background: #1f2733; color: #fff;
}
.brand { display: flex; align-items: center; gap: 10px; }
.brand-icon { font-size: 22px; color: #7db8ff; }
.brand-name { font-size: 20px; font-weight: 600; }
.brand-sub { font-size: 12px; color: #9aa4b2; }
.nav { display: flex; gap: 8px; }
.nav-btn {
  background: transparent; border: none; color: #c0c7d0; cursor: pointer;
  padding: 8px 16px; font-size: 14px; border-radius: 6px;
}
.nav-btn:hover { background: rgba(255,255,255,0.08); color: #fff; }
.nav-btn.active { background: #3a5b8c; color: #fff; }
.topbar-right { display: flex; align-items: center; }

.world-view, .chat-view, .story-view { padding: 20px 24px; }
.world-layout { display: grid; grid-template-columns: 1fr 380px; gap: 16px; }
.panel-title { font-size: 15px; font-weight: 600; color: #303133; margin-bottom: 12px; }

.map-panel { background: #fff; border-radius: 12px; padding: 20px; }
.world-map { width: 100%; height: 460px; border-radius: 8px; }
.map-bg { fill: #eef1f5; }
.forest { fill: #d6e8d0; opacity: 0.6; }
.mine { fill: #7a5c9e; }
.map-region-label { font-size: 9px; fill: #7d8b6a; font-weight: 500; }
.map-region-label.small { font-size: 8px; fill: #8a6fb0; }
.loc { stroke: #fff; stroke-width: 0.8; }
.loc-city { fill: #409eff; }
.loc-camp { fill: #e6a23c; }
.loc-forest { fill: #67c23a; }
.loc-mine { fill: #7a5c9e; }
.loc-inn { fill: #f56c6c; }
.loc-temple { fill: #909399; }
.loc-market { fill: #f78989; }
.loc-label { font-size: 8.5px; fill: #606266; font-weight: 500; }
.npc-dot { fill: #ff6b6b; stroke: #fff; stroke-width: 0.6; }
.npc-label { font-size: 7px; fill: #c0392b; }
.map-legend { display: flex; gap: 16px; margin-top: 12px; font-size: 12px; color: #606266; }
.legend-item { display: flex; align-items: center; gap: 5px; }
.dot { display: inline-block; width: 10px; height: 10px; border-radius: 50%; }
.dot.city { background: #409eff; }
.dot.forest { background: #67c23a; }
.dot.npc { background: #ff6b6b; }

.right-panel { display: flex; flex-direction: column; gap: 0; }
.npc-hall { background: #fff; border-radius: 12px; padding: 16px; max-height: 360px; overflow-y: auto; }
.npc-card {
  display: flex; align-items: flex-start; gap: 12px; padding: 12px;
  border-radius: 8px; cursor: pointer; transition: background 0.2s;
}
.npc-card:hover { background: #f5f7fa; }
.npc-avatar {
  width: 44px; height: 44px; border-radius: 50%; flex-shrink: 0;
  display: flex; align-items: center; justify-content: center;
  font-size: 20px; font-weight: 600; color: #fff;
}
.npc-avatar.small { width: 40px; height: 40px; font-size: 18px; }
.f-东境军团 { background: #3a6ea5; }
.f-中立 { background: #6b7a8f; }
.f-圣光教会 { background: #b08d4a; }
.npc-info { flex: 1; min-width: 0; }
.npc-name { font-size: 14px; font-weight: 600; color: #303133; }
.npc-faction { font-size: 12px; color: #909399; margin: 2px 0; }
.npc-bg {
  font-size: 12px; color: #606266; line-height: 1.5;
  display: -webkit-box; -webkit-line-clamp: 2; -webkit-box-orient: vertical; overflow: hidden;
}
.npc-enter { font-size: 12px; color: #409eff; white-space: nowrap; align-self: center; }

.event-stream { background: #fff; border-radius: 12px; padding: 16px; max-height: 260px; overflow-y: auto; }
.event-item { padding: 10px; border-left: 3px solid #ccc; margin-bottom: 8px; background: #fafafa; border-radius: 0 6px 6px 0; }
.event-item.evt-danger { border-left-color: #f56c6c; }
.event-item.evt-opportunity { border-left-color: #67c23a; }
.event-item.evt-gossip { border-left-color: #e6a23c; }
.event-item.evt-weather { border-left-color: #409eff; }
.event-item.evt-plot { border-left-color: #7a5c9e; }
.event-time { font-size: 11px; color: #c0c4cc; }
.event-title { font-size: 13px; font-weight: 600; color: #303133; margin: 2px 0; }
.event-desc { font-size: 12px; color: #606266; line-height: 1.5; }
.event-loc { font-size: 11px; color: #909399; margin-top: 3px; }

.faction-row { margin-top: 16px; }
.faction-cards { display: grid; grid-template-columns: repeat(3, 1fr); gap: 16px; }
.faction-card { background: #fff; border-radius: 12px; padding: 20px; }
.faction-name { font-size: 16px; font-weight: 600; color: #303133; }
.faction-motto { font-size: 13px; color: #7a5c9e; margin: 6px 0; }
.faction-desc { font-size: 13px; color: #606266; line-height: 1.6; }

.story-container { max-width: 720px; margin: 0 auto; background: #fff; border-radius: 12px; padding: 40px; }
.story-header { text-align: center; margin-bottom: 24px; }
.story-title { font-size: 32px; font-weight: 600; color: #303133; margin: 0; }
.story-subtitle { font-size: 14px; color: #909399; margin-top: 8px; }
.story-prologue {
  font-size: 15px; color: #606266; line-height: 1.9; padding: 20px;
  background: #f7f8fa; border-radius: 8px; margin-bottom: 24px;
}
.chapter { display: flex; gap: 16px; margin-bottom: 20px; }
.chapter-time {
  flex-shrink: 0; width: 70px; text-align: center; font-size: 12px; color: #409eff;
  padding-top: 4px; font-weight: 500;
}
.chapter-body { flex: 1; padding-left: 16px; border-left: 2px solid #e4e7ed; }
.chapter-title { font-size: 16px; font-weight: 600; color: #303133; margin-bottom: 6px; }
.chapter-content { font-size: 14px; color: #606266; line-height: 1.8; }

.chat-layout { display: grid; grid-template-columns: 1fr 320px; gap: 16px; height: calc(100vh - 100px); }
.chat-main { background: #fff; border-radius: 12px; display: flex; flex-direction: column; overflow: hidden; }
.chat-head { display: flex; align-items: center; gap: 12px; padding: 16px; border-bottom: 1px solid #ebeef5; }
.chat-npc-name { font-size: 16px; font-weight: 600; color: #303133; }
.chat-npc-title { font-size: 12px; color: #909399; margin-top: 2px; }
.chat-box { flex: 1; overflow-y: auto; padding: 16px; }
.msg { margin-bottom: 12px; display: flex; flex-direction: column; }
.msg.user { align-items: flex-end; }
.msg.npc { align-items: flex-start; }
.msg-content {
  max-width: 70%; padding: 10px 14px; border-radius: 8px;
  background: #f4f4f5; white-space: pre-wrap; word-break: break-word; font-size: 14px;
}
.msg.user .msg-content { background: #409eff; color: #fff; }
.msg-meta { font-size: 11px; color: #909399; margin-top: 4px; }
.input-row { display: flex; gap: 8px; padding: 12px; border-top: 1px solid #ebeef5; }

.chat-side { display: flex; flex-direction: column; gap: 12px; overflow-y: auto; }
.side-card { border-radius: 12px; }
.side-line { font-size: 13px; color: #606266; margin-bottom: 6px; line-height: 1.6; }
.memory-item { display: flex; align-items: flex-start; gap: 8px; margin-bottom: 8px; }
.memory-content { font-size: 12px; color: #606266; flex: 1; }
.empty { color: #c0c4cc; text-align: center; padding: 16px; font-size: 13px; }

/* 村庄视图 */
.village-view { padding: 20px 24px; }
.village-layout { display: grid; grid-template-columns: 1fr 340px; gap: 16px; }
.graph-panel { background: #fff; border-radius: 12px; padding: 20px; }
.graph-hint { font-size: 13px; color: #606266; margin-bottom: 12px; line-height: 1.6; }
.graph-hint .hl { color: #67c23a; font-weight: 600; }
.graph-svg { width: 100%; height: 560px; background: #fafbfc; border-radius: 8px; }
.graph-edge { stroke: #d0d5dd; stroke-width: 1.2; }
.graph-edge.edge-KNOWS { stroke: #67c23a; stroke-width: 1.6; }
.graph-edge.edge-CRUSH_ON { stroke: #f56c6c; stroke-dasharray: 4 3; }
.graph-edge.edge-OWES { stroke: #e6a23c; stroke-dasharray: 4 3; }
.graph-edge.edge-RIVALS { stroke: #f56c6c; stroke-width: 1.6; }
.graph-edge.edge-FAMILY_OF { stroke: #409eff; stroke-width: 1.6; }
.edge-label { font-size: 9px; fill: #909399; text-anchor: middle; }
.graph-node { cursor: pointer; }
.graph-node:hover circle { stroke: #409eff; stroke-width: 2; }
.node-player { fill: #67c23a; stroke: #fff; stroke-width: 2; }
.node-npc { fill: #409eff; stroke: #fff; stroke-width: 1.5; }
.node-location { fill: #909399; stroke: #fff; stroke-width: 1; }
.node-item { fill: #e6a23c; stroke: #fff; stroke-width: 1; }
.node-quest { fill: #f56c6c; stroke: #fff; stroke-width: 1; }
.node-label { font-size: 11px; fill: #303133; font-weight: 500; pointer-events: none; }
.node-sub { font-size: 9px; fill: #67c23a; pointer-events: none; }
.graph-legend { display: flex; gap: 16px; margin-top: 12px; font-size: 12px; color: #606266; flex-wrap: wrap; }
.lg-item { display: flex; align-items: center; gap: 5px; }
.lg-dot { display: inline-block; width: 10px; height: 10px; border-radius: 50%; }
.l-player { background: #67c23a; }
.l-npc { background: #409eff; }
.l-location { background: #909399; }
.l-item { background: #e6a23c; }
.l-quest { background: #f56c6c; }

.explore-panel { background: #fff; border-radius: 12px; padding: 20px; overflow-y: auto; max-height: 720px; }
.selected-info { margin-bottom: 8px; }
.sel-name { font-size: 16px; font-weight: 600; color: #303133; display: flex; align-items: center; gap: 8px; margin-bottom: 8px; }
.sel-desc { font-size: 13px; color: #606266; line-height: 1.6; margin-bottom: 6px; }
.sel-role { font-size: 12px; color: #909399; margin-bottom: 10px; }
.sel-relations { border-top: 1px solid #ebeef5; padding-top: 10px; }
.sel-relations-title { font-size: 13px; font-weight: 600; color: #303133; margin-bottom: 8px; }
.sel-relation-item { font-size: 12px; color: #606266; padding: 4px 0; line-height: 1.5; }
.rel-type { display: inline-block; padding: 1px 6px; border-radius: 4px; font-size: 11px; color: #fff; margin-right: 6px; background: #909399; }
.rel-KNOWS { background: #67c23a; }
.rel-CRUSH_ON { background: #f56c6c; }
.rel-OWES { background: #e6a23c; }
.rel-RIVALS { background: #f56c6c; }
.rel-FAMILY_OF { background: #409eff; }
.rel-FRIEND_OF { background: #409eff; }
.rel-note { color: #c0c4cc; }
.sel-actions { margin-top: 12px; display: flex; gap: 8px; }
.selected-empty { color: #c0c4cc; font-size: 13px; text-align: center; padding: 30px 0; }
.gossip-result { border-top: 1px solid #ebeef5; padding-top: 10px; }
.gossip-text { font-size: 13px; color: #606266; line-height: 1.7; background: #f7f8fa; padding: 12px; border-radius: 8px; }
.known-list { margin-top: 4px; }
.known-item { display: flex; align-items: center; gap: 12px; padding: 6px 0; }
.known-name { width: 80px; font-size: 13px; color: #303133; flex-shrink: 0; }
.known-favor { flex: 1; }

/* NPC 管理视图 */
.admin-view { padding: 20px 24px; }
.admin-layout { display: grid; grid-template-columns: 240px 1fr 320px; gap: 16px; }
.admin-left, .admin-main, .admin-right { background: #fff; border-radius: 12px; padding: 20px; }
.admin-npc-list { max-height: 520px; overflow-y: auto; }
.admin-npc-item { padding: 10px 12px; border-radius: 8px; cursor: pointer; margin-bottom: 6px; transition: background 0.2s; }
.admin-npc-item:hover { background: #f5f7fa; }
.admin-npc-item.active { background: #ecf5ff; border: 1px solid #b3d8ff; }
.admin-npc-name { font-size: 14px; font-weight: 600; color: #303133; }
.admin-npc-id { font-size: 11px; color: #c0c4cc; margin-top: 2px; }
.editor-panel { max-height: 600px; overflow-y: auto; }
.editor-actions { display: flex; gap: 8px; margin-top: 12px; }
.admin-empty { color: #c0c4cc; text-align: center; padding: 60px 0; font-size: 14px; }
.action-list { max-height: 200px; overflow-y: auto; }
.action-item { display: flex; justify-content: space-between; padding: 8px 0; border-bottom: 1px dashed #f0f0f0; }
.action-name { font-size: 13px; color: #303133; font-weight: 500; }
.action-type { font-size: 12px; color: #909399; }
.mem-toolbar { margin-bottom: 8px; }
.add-memory-form { background: #f7f8fa; border-radius: 8px; padding: 10px; margin-bottom: 10px; }
.mem-nums { display: flex; align-items: center; gap: 6px; margin: 4px 0; }
.mem-nums span { font-size: 12px; color: #606266; }
.mem-list { max-height: 280px; overflow-y: auto; }
.mem-item { padding: 8px 0; border-bottom: 1px dashed #f0f0f0; }
.mem-content { font-size: 13px; color: #606266; margin: 4px 0; line-height: 1.5; }
.mem-meta { font-size: 11px; color: #c0c4cc; }
</style>
