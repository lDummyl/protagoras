package com.protagoras.debate.parser;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class TranscriptParser {

    private static final Pattern TIMESTAMP_LINE = Pattern.compile("^\\d{2}:\\d{2}:\\d{2} — (.+)$");

    private final List<String> rawLines;

    public TranscriptParser(Path filePath) throws IOException {
        this.rawLines = Files.readAllLines(filePath);
    }

    public TotalSpeakerLines parse() {
        List<String> speaker1 = new ArrayList<>();
        List<String> speaker2 = new ArrayList<>();
        List<SpeakerLine> ordered = new ArrayList<>();

        String currentSpeaker = "SPEAKER_1";
        StringBuilder buffer = new StringBuilder();

        for (String line : rawLines) {
            String trimmed = line.trim();
            if (trimmed.isEmpty()) {
                flushOrdered(buffer, currentSpeaker, ordered);
                buffer = new StringBuilder();
                continue;
            }

            if (isSpeakerTag(trimmed)) {
                flushOrdered(buffer, currentSpeaker, ordered);
                buffer = new StringBuilder();
                currentSpeaker = resolveSpeaker(trimmed);
                continue;
            }

            Matcher m = TIMESTAMP_LINE.matcher(trimmed);
            if (m.find()) {
                if (buffer.length() > 0) buffer.append(" ");
                buffer.append(m.group(1));
            }
        }

        flushOrdered(buffer, currentSpeaker, ordered);

        for (SpeakerLine sl : ordered) {
            if (sl.isSpeaker1()) speaker1.add(sl.text());
            else speaker2.add(sl.text());
        }

        return new TotalSpeakerLines(speaker1, speaker2, ordered);
    }

    private boolean isSpeakerTag(String line) {
        return line.startsWith("Спикер");
    }

    private String resolveSpeaker(String tag) {
        if (tag.equals("Спикер 2:")) return "SPEAKER_2";
        return "SPEAKER_1";
    }

    private void flushOrdered(StringBuilder buffer, String speaker,
                              List<SpeakerLine> ordered) {
        if (buffer.length() == 0) return;
        String text = buffer.toString().trim();
        if (text.isEmpty()) return;
        ordered.add(new SpeakerLine(speaker, text));
    }

    public record SpeakerLine(String speaker, String text) {
        public boolean isSpeaker1() { return "SPEAKER_1".equals(speaker); }
    }

    public record TotalSpeakerLines(List<String> speaker1, List<String> speaker2,
                                    List<SpeakerLine> ordered) {
        public int totalLines() { return ordered.size(); }
    }
}