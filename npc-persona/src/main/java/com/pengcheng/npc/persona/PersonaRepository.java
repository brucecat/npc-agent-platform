package com.pengcheng.npc.persona;

import com.pengcheng.npc.model.Persona;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 人设仓库 —— 存储 NPC 人设
 */
public class PersonaRepository {

    private final Map<String, Persona> personas = new ConcurrentHashMap<>();

    public void save(Persona persona) {
        personas.put(persona.getNpcId(), persona);
    }

    public Persona get(String npcId) {
        return personas.get(npcId);
    }

    public java.util.List<Persona> all() {
        return personas.values().stream().toList();
    }
}
