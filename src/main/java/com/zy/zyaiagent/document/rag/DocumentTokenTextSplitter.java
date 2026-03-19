package com.zy.zyaiagent.document.rag;

import org.springframework.ai.document.Document;
import org.springframework.ai.transformer.splitter.TokenTextSplitter;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class DocumentTokenTextSplitter {

    private final TokenTextSplitter splitter;

    public DocumentTokenTextSplitter() {
        this.splitter = new TokenTextSplitter(300, 60, 10, 5000, true);
    }

    public List<Document> split(List<Document> documents) {
        return splitter.apply(documents);
    }

    public List<Document> split(Document document) {
        return splitter.apply(List.of(document));
    }
}

