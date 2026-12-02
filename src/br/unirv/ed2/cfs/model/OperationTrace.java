package br.unirv.ed2.cfs.model;

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;

public class OperationTrace {

    public enum Category {
        INFO("INFO"),
        INSERT("INSERÇÃO"),
        SEARCH("BUSCA"),
        ROTATION("ROTAÇÃO"),
        RECOLOR("RECOLORAÇÃO"),
        DOUBLE_BLACK("DUPLO-PRETO"),
        SCHEDULER("CFS"),
        ERROR("ERRO");

        private final String tag;

        Category(String tag) {
            this.tag = tag;
        }

        public String getTag() {
            return tag;
        }
    }

    private static final DateTimeFormatter TIME_FMT = DateTimeFormatter.ofPattern("HH:mm:ss");

    private final String timestamp;
    private final Category category;
    private final String message;

    public OperationTrace(Category category, String message) {
        this.timestamp = LocalTime.now().format(TIME_FMT);
        this.category = category;
        this.message = message;
    }

    public String getTimestamp() {
        return timestamp;
    }

    public Category getCategory() {
        return category;
    }

    public String getMessage() {
        return message;
    }

    @Override
    public String toString() {
        return String.format("[%s] [%-11s] %s", timestamp, category.getTag(), message);
    }
}
