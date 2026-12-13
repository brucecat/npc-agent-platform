package com.pengcheng.npc.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * 世界观背景故事 —— 霜铁城的完整叙事设定
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class WorldStory {

    /** 世界名称 */
    private String worldName;

    /** 副标题 */
    private String subtitle;

    /** 开篇引言 */
    private String prologue;

    /** 章节列表（按时间/主题展开） */
    private List<StoryChapter> chapters;
}
