package com.protagoras.debate;

import com.protagoras.debate.service.YouTubeAnalysisService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
class YouTubeDebateAnalysisTest {

    @Autowired
    private YouTubeAnalysisService youtubeAnalysisService;

    @Test
    void analyzeEtherDebate() throws Exception {
        var result = youtubeAnalysisService.analyzeFromSubtitles("sGcakpd95Zw");

        assertNotNull(result.analysis());
        assertFalse(result.analysis().isEmpty());
        assertTrue(result.ratingB() > result.ratingA(),
            "Ведущий (Участник 2) должен быть убедительнее адепта эфира (Участник 1). "
            + "Рейтинг: " + result.ratingA() + " vs " + result.ratingB());
    }

    @Test
    void analyzeBibleDebate() throws Exception {
        var result = youtubeAnalysisService.analyzeCorrectedTranscript("6glMG6bFJcw");

        assertNotNull(result.analysis());
        assertFalse(result.analysis().isEmpty());
    }

    @Test
    void analyzeScienceZombieDebate() throws Exception {
        var result = youtubeAnalysisService.analyzeFromSubtitles("jJkBKNicKVc");

        assertNotNull(result.analysis());
        assertFalse(result.analysis().isEmpty());
        assertTrue(result.ratingB() > result.ratingA(),
            "Ведущий (Участник 2) должен быть убедительнее гостя (Участник 1). "
            + "Рейтинг: " + result.ratingA() + " vs " + result.ratingB());
    }
}
