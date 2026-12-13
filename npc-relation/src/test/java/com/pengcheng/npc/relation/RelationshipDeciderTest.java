package com.pengcheng.npc.relation;

import com.pengcheng.npc.model.RelationshipState;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * 关系效用函数测试
 */
class RelationshipDeciderTest {

    @Test
    void testHighTrustLeadsToHighAcceptance() {
        RelationshipDecider decider = new RelationshipDecider();
        RelationshipState highTrust = RelationshipState.builder()
                .playerId("p1").npcId("n1")
                .trust(80).favor(70).hostility(0).interest(50)
                .promises(List.of()).build();

        double acceptance = decider.acceptance(highTrust, "quest");
        assertTrue(acceptance >= 0.5, "高信任应接受任务请求");
    }

    @Test
    void testLowTrustRejected() {
        RelationshipDecider decider = new RelationshipDecider();
        RelationshipState lowTrust = RelationshipState.builder()
                .playerId("p1").npcId("n1")
                .trust(10).favor(10).hostility(80).interest(0)
                .promises(List.of()).build();

        double acceptance = decider.acceptance(lowTrust, "recruit");
        assertTrue(acceptance < 0.5, "低信任高敌意应拒绝招募");
    }

    @Test
    void testUpdateRelationClamped() {
        RelationshipDecider decider = new RelationshipDecider();
        RelationshipState state = RelationshipState.builder()
                .playerId("p1").npcId("n1")
                .trust(95).favor(50).hostility(0).interest(50)
                .promises(List.of()).build();

        decider.updateRelation(state, 20, 0, 0);
        assertEquals(100, state.getTrust(), "信任度应被钳制在 100");
    }
}
