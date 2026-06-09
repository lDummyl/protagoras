package com.protagoras.debate.service;

import com.protagoras.debate.model.Message;
import com.protagoras.debate.model.ParticipantRole;
import com.protagoras.debate.parser.TranscriptParser;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Service;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Service
public class YouTubeAnalysisService {

    private static final Logger log = LoggerFactory.getLogger(YouTubeAnalysisService.class);
    private static final Path OUTPUT_DIR = Paths.get("target", "yt");

    @Autowired
    private MiniMaxAiService miniMaxAiService;

    public Result analyzeCorrectedTranscript(String videoId) throws Exception {
        Path videoDir = OUTPUT_DIR.resolve(videoId);
        Files.createDirectories(videoDir);

        Path transcriptFile = new ClassPathResource("yt_" + videoId + ".txt").getFile().toPath();
        Files.copy(transcriptFile, videoDir.resolve("transcript.txt"), java.nio.file.StandardCopyOption.REPLACE_EXISTING);

        TranscriptParser.TotalSpeakerLines parsed = new TranscriptParser(transcriptFile).parse();
        List<Message> messages = new ArrayList<>();
        for (TranscriptParser.SpeakerLine sl : parsed.ordered()) {
            ParticipantRole role = sl.isSpeaker1() ? ParticipantRole.DEBATER_A : ParticipantRole.DEBATER_B;
            messages.add(new Message(UUID.randomUUID().toString(), role, sl.text()));
        }
        log.info("Parsed {} lines from corrected transcript", messages.size());

        String prompt = buildDebatePrompt(messages);
        AiService.AiResponse response = miniMaxAiService.chatWithUsage(prompt).block();
        logTokens(response);

        String analysis = response.content();
        String transcript = Files.readString(transcriptFile);
        saveDebateReport(videoId, transcript, analysis);

        return parseResult(analysis);
    }

    public Result analyzeFromSubtitles(String videoId) throws Exception {
        Path videoDir = OUTPUT_DIR.resolve(videoId);
        Files.createDirectories(videoDir);

        Path subtitleFile = Paths.get("target", "yt_" + videoId + ".txt");
        if (!Files.exists(subtitleFile)) {
            throw new IllegalStateException("Subtitle file not found: " + subtitleFile);
        }

        String rawText = Files.readString(subtitleFile);
        log.info("Read {} chars from subtitle text", rawText.length());

        Files.copy(subtitleFile, videoDir.resolve("transcript.txt"), java.nio.file.StandardCopyOption.REPLACE_EXISTING);

        String prompt = buildSubtitlePrompt(rawText);
        AiService.AiResponse response = miniMaxAiService.chatWithUsage(prompt, 4000, 300).block();
        logTokens(response);

        String analysis = response.content();
        saveDebateReport(videoId, rawText, analysis);

        return parseResult(analysis);
    }

    public Result analyzeLecture(String videoId) throws Exception {
        Path videoDir = OUTPUT_DIR.resolve(videoId);
        Files.createDirectories(videoDir);

        Path subtitleFile = Paths.get("target", "yt_" + videoId + ".txt");
        if (!Files.exists(subtitleFile)) {
            throw new IllegalStateException("Subtitle file not found: " + subtitleFile);
        }

        String rawText = Files.readString(subtitleFile);
        log.info("Read {} chars from lecture transcript", rawText.length());

        Files.copy(subtitleFile, videoDir.resolve("transcript.txt"), java.nio.file.StandardCopyOption.REPLACE_EXISTING);

        String prompt = buildLecturePrompt(rawText);
        AiService.AiResponse response = miniMaxAiService.chatWithUsage(prompt, 10000, 600).block();
        logTokens(response);

        String analysis = response.content();
        saveLectureReport(videoId, rawText, analysis);

        return parseResult(analysis);
    }

    private void logTokens(AiService.AiResponse response) {
        double costCents = response.costUsd() * 100;
        log.info("Tokens: prompt={}, completion={}, cost={} cents",
            response.promptTokens(), response.completionTokens(),
            String.format("%.4f", costCents));
    }

    private String buildDebatePrompt(List<Message> messages) {
        StringBuilder sb = new StringBuilder();
        sb.append("Ты — арбитр дебатов. Проанализируй этот диалог между двумя участниками.\n");
        sb.append("Уделяй внимание интонации, контексту и подтексту — они могут менять смысл сказанного.\n\n");
        sb.append("Определи:\n");
        sb.append("1. Кто из участников победил в споре и почему?\n");
        sb.append("2. Насколько логичны и обоснованы аргументы каждого?\n");
        sb.append("3. Кто привел более достоверные факты?\n\n");
        sb.append("Шкала рейтинга спикеров (0-9):\n");
        sb.append("0 — тупой колхозник\n");
        sb.append("1 — школьник\n");
        sb.append("2 — слесарюга-алкаш\n");
        sb.append("3 — Прилежный ученик\n");
        sb.append("4 — одарённый отличник\n");
        sb.append("5 — учитель сельской школы\n");
        sb.append("6 — Доцент кафедры\n");
        sb.append("7 — Академик\n");
        sb.append("8 — Нобелевский лауреат\n");
        sb.append("9 — Перельман\n\n");
        sb.append("Закончи ответ одной строкой: РЕЙТИНГ: X / Y\n\n");
        sb.append("Диалог:\n");
        for (Message msg : messages) {
            String role = msg.getRole() == ParticipantRole.DEBATER_A ? "Спикер 1" : "Спикер 2";
            sb.append(role).append(": ").append(msg.getContent()).append("\n");
        }
        sb.append("\nКто победил и почему?");
        return sb.toString();
    }

    private String buildSubtitlePrompt(String transcript) {
        StringBuilder sb = new StringBuilder();
        sb.append("Ты — арбитр дебатов. Проанализируй эту дискуссию.\n");
        sb.append("Участник 1 — адепт эфиродинамики (защищает теорию эфира).\n");
        sb.append("Участник 2 — ведущий (критикует, задаёт вопросы).\n");
        sb.append("Уделяй внимание интонации и подтексту — они могут менять смысл сказанного.\n\n");
        sb.append("Оцени каждого участника по шкале 0-9:\n");
        sb.append("0 — тупой колхозник, 1 — школьник, 2 — слесарюга-алкаш, 3 — прилежный ученик,\n");
        sb.append("4 — одарённый отличник, 5 — учитель сельской школы, 6 — доцент кафедры,\n");
        sb.append("7 — академик, 8 — нобелевский лауреат, 9 — Перельман\n\n");
        sb.append("Закончи одной строкой: РЕЙТИНГ: X / Y (X — Участник 1, Y — Участник 2)\n\n");
        sb.append("Дискуссия:\n");
        sb.append(transcript).append("\n\n");
        sb.append("Кто убедительнее и почему?");
        return sb.toString();
    }

    private String buildLecturePrompt(String transcript) {
        StringBuilder sb = new StringBuilder();
        sb.append("Ты — эксперт-рецензент. Проанализируй эту лекцию по существу.\n");
        sb.append("Оцени:\n");
        sb.append("1. Фактическую достоверность — насколько утверждения лектора соответствуют науке\n");
        sb.append("2. Логику и обоснованность — есть ли в рассуждениях ошибки, подмены понятий, софизмы\n");
        sb.append("3. Качество аргументации — использует ли лектор доказательства или голословные заявления\n");
        sb.append("4. Честность — замалчивает ли лектор контраргументы, искажает ли позицию оппонентов\n\n");
        sb.append("Шкала оценки лектора (0-9):\n");
        sb.append("0 — тупой колхозник, 1 — школьник несёт чушь с умным видом,\n");
        sb.append("2 — слесарюга-алкаш, 3 — прилежный ученик (старается но не хватает знаний),\n");
        sb.append("4 — одарённый отличник, 5 — учитель сельской школы,\n");
        sb.append("6 — доцент кафедры (знает предмет, но может ошибаться),\n");
        sb.append("7 — академик, 8 — нобелевский лауреат, 9 — Перельман\n\n");
        sb.append("Разбери конкретные тезисы лекции, укажи ошибки и искажения.\n");
        sb.append("Закончи одной строкой: ОЦЕНКА: X\n\n");
        sb.append("Текст лекции:\n");
        sb.append(transcript).append("\n\n");
        sb.append("Вердикт по существу:");
        return sb.toString();
    }

    private void saveDebateReport(String videoId, String transcript, String analysis) throws Exception {
        Path reportFile = OUTPUT_DIR.resolve(videoId).resolve("report.txt");
        String ratingLine = extractRating(analysis);
        StringBuilder report = new StringBuilder();
        report.append("=== YOUTUBE DEBATE ANALYSIS ===\n");
        report.append("Video: ").append(videoId).append(" (https://www.youtube.com/watch?v=").append(videoId).append(")\n");
        if (ratingLine != null) {
            report.append("\n━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━\n");
            report.append("         РЕЙТИНГ СПИКЕРОВ\n");
            report.append("━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━\n");
            report.append("  ").append(ratingLine).append("\n");
            report.append("━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━\n\n");
        }
        report.append("=== TRANSCRIPT ===\n").append(transcript).append("\n");
        report.append("=== ANALYSIS ===\n").append(analysis).append("\n");
        Files.writeString(reportFile, report.toString());
        log.info("Report saved to {}", reportFile);
    }

    private void saveLectureReport(String videoId, String transcript, String analysis) throws Exception {
        Path reportFile = OUTPUT_DIR.resolve(videoId).resolve("report.txt");
        String ratingLine = extractRating(analysis);
        StringBuilder report = new StringBuilder();
        report.append("=== YOUTUBE LECTURE ANALYSIS ===\n");
        report.append("Video: ").append(videoId).append(" (https://www.youtube.com/watch?v=").append(videoId).append(")\n");
        if (ratingLine != null) {
            report.append("\n━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━\n");
            report.append("         ОЦЕНКА ЛЕКЦИИ\n");
            report.append("━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━\n");
            report.append("  ").append(ratingLine).append("\n");
            report.append("━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━\n\n");
        }
        report.append("=== TRANSCRIPT ===\n").append(transcript).append("\n");
        report.append("=== ANALYSIS ===\n").append(analysis).append("\n");
        Files.writeString(reportFile, report.toString());
        log.info("Lecture report saved to {}", reportFile);
    }

    private String extractRating(String analysis) {
        for (String line : analysis.split("\n")) {
            String t = line.trim();
            if (t.startsWith("РЕЙТИНГ:") || t.startsWith("ОЦЕНКА:")
                || t.matches("^\\*\\*РЕЙТИНГ:.*") || t.matches("^\\*\\*ОЦЕНКА:.*")) {
                return t;
            }
        }
        return null;
    }

    private Result parseResult(String analysis) {
        String ratingLine = extractRating(analysis);
        int a = 0, b = 0;
        if (ratingLine != null) {
            String numeric = ratingLine.replaceAll("[^0-9/]", "");
            String[] parts = numeric.split("/");
            if (parts.length >= 2) {
                a = Integer.parseInt(parts[0].trim());
                b = Integer.parseInt(parts[1].trim());
            } else if (parts.length == 1 && !parts[0].isEmpty()) {
                a = Integer.parseInt(parts[0].trim());
            }
        } else {
            java.util.regex.Matcher m = java.util.regex.Pattern.compile("(?:оцен|рейтинг)[^0-9]*?([0-9])").matcher(analysis.toLowerCase());
            if (m.find()) {
                a = Integer.parseInt(m.group(1));
            }
        }
        return new Result(analysis, a, b);
    }

    public record Result(String analysis, int ratingA, int ratingB) {}
}
