package com.example.kursed.student.service;

import com.example.kursed.student.dto.Program;
import com.example.kursed.student.dto.StudyDetails;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;
import org.springframework.web.util.HtmlUtils;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Component
public class StudyCertificateRenderer {
    private static final String TEMPLATE = "templates/study-certificate.html";
    private static final String MISSING_VALUE = "—";
    private static final String DIRECTION_LABEL = "%s · %s";
    private static final Pattern FIELD = Pattern.compile("\\{\\{([a-zA-Z]+)}}");

    private final String html;

    public StudyCertificateRenderer() throws IOException {
        html = new ClassPathResource(TEMPLATE).getContentAsString(StandardCharsets.UTF_8);
    }

    public byte[] render(StudyDetails details, Program program, String recordBookNumber) {
        var study = details.study();
        String direction = study.directionCode();
        if (program != null) {
            direction = direction == null ? program.programName() : DIRECTION_LABEL.formatted(direction, program.programName());
        }
        var fields = Map.of("name", escape(details.fullName()), "faculty", escape(study.faculty()),
            "direction", escape(direction), "studyForm", escape(program == null ? null : program.studyForm()),
            "group", escape(study.group()), "recordBookNumber", escape(recordBookNumber));
        return FIELD.matcher(html).replaceAll(field -> Matcher.quoteReplacement(fields.getOrDefault(field.group(1), MISSING_VALUE)))
            .getBytes(StandardCharsets.UTF_8);
    }

    private String escape(String text) {
        return HtmlUtils.htmlEscape(text == null ? MISSING_VALUE : text, StandardCharsets.UTF_8.name());
    }
}
