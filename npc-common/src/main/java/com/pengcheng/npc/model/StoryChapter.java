package com.pengcheng.npc.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 世界观章节 —— 背景故事的一个片段
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class StoryChapter {

    /** 章节标题 */
    private String title;

    /** 章节正文 */
    private String content;

    /** 时间标记（如"三年前"、"如今"） */
    private String timeLabel;
}
