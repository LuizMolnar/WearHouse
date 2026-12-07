package use_case.suggest_clothing;

import java.util.List;

/** Plain immutable response data: no Swing components or database objects. */
public final class SuggestClothingOutputData {
    /** One item of the ranked column. */
    public static final class SuggestionData {
        public final String id;
        public final String name;
        public final String type;
        public final String imagePath;
        public final double score;

        public SuggestionData(String id, String name, String type, String imagePath, double score) {
            this.id = id;
            this.name = name;
            this.type = type;
            this.imagePath = imagePath;
            this.score = score;
        }
    }

    public final String targetType;
    /** Every item of the target type, most compatible first. */
    public final List<SuggestionData> suggestions;
    public final String message;

    public SuggestClothingOutputData(String targetType, List<SuggestionData> suggestions, String message) {
        this.targetType = targetType;
        this.suggestions = List.copyOf(suggestions);
        this.message = message;
    }
}
