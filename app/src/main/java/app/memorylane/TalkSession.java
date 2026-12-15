package app.memorylane;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

final class TalkSession {
    interface Service {
        String reply(String excerpt, List<String> turns) throws IOException;
    }

    static final Service DEMO = (excerpt, turns) ->
            turns.size() == 1 ? "What part of that stands out to you?"
                    : "Take your time. Is there anything else you'd like to share?";

    private final Service service;
    private final String excerpt;
    private final List<String> turns = new ArrayList<>();

    TalkSession(Service service, String excerpt) {
        this.service = service;
        this.excerpt = excerpt;
    }

    String send(String text, boolean connected) throws IOException {
        String normalized = text.toLowerCase(Locale.ROOT).replaceAll("[^a-z ]", " ");
        String answer;
        if (normalized.matches(".*(in danger|immediate danger|unsafe|not safe|kill myself|hurt myself|end my life|suicid|attack(ed|ing)|hurt me|kill me|overdos|going to hurt|harm myself|can t stay safe).*")) {
            answer = "Please contact local emergency services now. If you can, move to safety "
                    + "and ask someone you trust to stay with you. I can't call for help.";
        } else {
            if (!connected) throw new IOException();
            List<String> request = new ArrayList<>(turns);
            request.add(text);
            answer = service.reply(excerpt, Collections.unmodifiableList(request));
        }
        turns.add(text);
        turns.add(answer);
        return answer;
    }
}
