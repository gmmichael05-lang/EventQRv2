package com.eventqr.evaluation;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.OptionalDouble;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.stereotype.Component;

@Component
class RatingAggregator {
    static final double TARGET = 4.0;

    /** Means of all ratings on each construct, and over both; null without responses. */
    record GroupMeans(int responses, Double usefulness, Double easeOfUse, Double mean, Boolean usefulnessMet,
                      Boolean easeOfUseMet, Boolean met) {
    }

    record RatingSummary(int responses, GroupMeans overall, Map<UserGroup, GroupMeans> groups) {
    }

    RatingSummary means(List<QuestionnaireResponse> responses, List<QuestionnaireAnswer> answers,
                        List<QuestionnaireItem> items) {
        Map<Long, Construct> construct = items.stream().collect(Collectors.toMap(i -> i.itemId, i -> i.construct));
        Map<Long, QuestionnaireResponse> byId = responses.stream()
                .collect(Collectors.toMap(r -> r.responseId, Function.identity()));
        Map<UserGroup, GroupMeans> groups = new EnumMap<>(UserGroup.class);
        for (UserGroup g : UserGroup.values()) {
            List<QuestionnaireAnswer> mine = answers.stream().filter(a -> byId.get(a.responseId).userGroup == g).toList();
            groups.put(g, group((int) responses.stream().filter(r -> r.userGroup == g).count(), mine, construct));
        }
        return new RatingSummary(responses.size(), group(responses.size(), answers, construct), groups);
    }

    private static GroupMeans group(int count, List<QuestionnaireAnswer> answers, Map<Long, Construct> construct) {
        Double u = mean(answers.stream().filter(a -> construct.get(a.itemId) == Construct.PERCEIVED_USEFULNESS).toList());
        Double e = mean(answers.stream().filter(a -> construct.get(a.itemId) == Construct.PERCEIVED_EASE_OF_USE).toList());
        Double all = mean(answers);
        return new GroupMeans(count, u, e, all, u == null ? null : u >= TARGET, e == null ? null : e >= TARGET,
                all == null ? null : all >= TARGET);
    }

    private static Double mean(List<QuestionnaireAnswer> answers) {
        OptionalDouble avg = answers.stream().mapToInt(a -> a.rating).average();
        return avg.isPresent() ? Math.round(avg.getAsDouble() * 100) / 100.0 : null;
    }
}
