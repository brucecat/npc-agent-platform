package com.pengcheng.npc.bootstrap.service;

import com.pengcheng.npc.model.Faction;
import com.pengcheng.npc.model.Location;
import com.pengcheng.npc.model.StoryChapter;
import com.pengcheng.npc.model.WorldEvent;
import com.pengcheng.npc.model.WorldStory;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * 世界服务 —— 管理霜铁城的世界地图、势力、背景故事与动态事件
 * <p>让世界"会呼吸"：事件按时间推进，NPC 可因事件改变话题</p>
 */
@Service
public class WorldService {

    private final AtomicInteger eventSeq = new AtomicInteger(0);
    private final List<Location> locations = new CopyOnWriteArrayList<>();
    private final List<Faction> factions = new CopyOnWriteArrayList<>();
    private final List<WorldEvent> events = new CopyOnWriteArrayList<>();
    private volatile WorldStory story;
    private volatile String currentEventTitle = "";

    public void registerLocation(Location loc) {
        locations.add(loc);
    }

    public void registerFaction(Faction faction) {
        factions.add(faction);
    }

    public void setStory(WorldStory story) {
        this.story = story;
    }

    public void pushEvent(WorldEvent event) {
        events.add(0, event);
        if (events.size() > 50) {
            events.remove(events.size() - 1);
        }
        currentEventTitle = event.getTitle();
    }

    public List<Location> getLocations() {
        return locations;
    }

    public List<Faction> getFactions() {
        return factions;
    }

    public List<WorldEvent> getEvents() {
        return events;
    }

    public WorldStory getStory() {
        return story;
    }

    public String getCurrentEventTitle() {
        return currentEventTitle;
    }

    /** 生成一个动态世界事件（供前端手动触发或后台定时调用） */
    public WorldEvent spawnRandomEvent() {
        String[][] pool = {
            {"danger", "东边森林的野兽暴动", "野兽成群冲出森林，哨所已进入戒备状态", "东边森林", "npc-guard"},
            {"opportunity", "商队即将抵达", "贾三的商队带着稀有的黑雾矿石样本回来了", "南门集市", "npc-merchant"},
            {"gossip", "酒馆里的流言", "有旅人声称在森林深处见到了会动的石像", "霜铁酒馆", "npc-innkeeper"},
            {"weather", "边境寒潮来袭", "一股寒潮正从北境袭来，哨所需要储备物资", "霜铁城", "npc-healer"},
            {"plot", "教会使者现身", "一位教会使者低调入城，四处打探黑雾矿石的消息", "霜铁城", "npc-priest"}
        };
        String[] pick = pool[eventSeq.getAndIncrement() % pool.length];
        WorldEvent e = WorldEvent.builder()
                .eventId("evt-" + System.currentTimeMillis())
                .type(pick[0])
                .title(pick[1])
                .description(pick[2])
                .location(pick[3])
                .relatedNpc(pick[4])
                .timestamp(Instant.now())
                .build();
        pushEvent(e);
        return e;
    }
}
