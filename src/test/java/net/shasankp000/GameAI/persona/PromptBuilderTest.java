package net.shasankp000.GameAI.persona;

import net.shasankp000.GameAI.mood.AffectiveState;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class PromptBuilderTest {

    @Test
    void buildIncludesBaseIdentityPersonaAndMoodFragments() {
        PersonaTemplate persona = PersonaRegistry.getActive("TestBot");
        AffectiveState mood = new AffectiveState(0.8f, 0.9f);

        String prompt = PromptBuilder.build("TestBot", persona, mood);

        assertTrue(prompt.contains("TestBot"));
        assertTrue(prompt.contains("Personality: "));
        assertTrue(prompt.contains(persona.basePromptFragment()));
        assertTrue(prompt.contains("Current mood: "));
    }

    @Test
    void buildOmitsOptionalLayersWhenNull() {
        String prompt = PromptBuilder.build("TestBot", null, null);
        assertTrue(prompt.contains("TestBot"));
        assertFalse(prompt.contains("Personality: "));
        assertFalse(prompt.contains("Current mood: "));
    }
}
