package com.pengcheng.npc.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 世界地点 —— 霜铁城世界地图上的地标
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Location {

    /** 地点 ID */
    private String locationId;

    /** 名称 */
    private String name;

    /** 类型（city/forest/mine/inn/temple/market/camp） */
    private String type;

    /** 位置（x,y） */
    private double x;
    private double y;

    /** 描述 */
    private String description;

    /** 关联势力 */
    private String faction;
}
