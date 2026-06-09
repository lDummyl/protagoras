package com.protagoras.debate;

import com.protagoras.debate.service.YouTubeAnalysisService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
class YouTubeLectureAnalysisTest {

    @Autowired
    private YouTubeAnalysisService youtubeAnalysisService;

    @Test
    void analyzeNuclearWinterLecture() throws Exception {
        var result = youtubeAnalysisService.analyzeLecture("MaQb5Zrqp8s");

        assertNotNull(result.analysis());
        assertFalse(result.analysis().isEmpty());
        assertTrue(result.ratingA() >= 0 && result.ratingA() <= 9);
    }
}
