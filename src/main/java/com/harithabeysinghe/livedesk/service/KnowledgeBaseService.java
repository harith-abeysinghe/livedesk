package com.harithabeysinghe.livedesk.service;

import com.harithabeysinghe.livedesk.dto.ArticleChangeDto;
import com.harithabeysinghe.livedesk.dto.KnowledgeChunkDto;

import java.util.List;

/** The help-centre vector index, kept in step with the shop database by CDC events. */
public interface KnowledgeBaseService {

    /** Re-indexes an inserted or updated article, or removes it when it was deleted or unpublished. */
    void applyArticleChange(ArticleChangeDto change);

    List<KnowledgeChunkDto> search(String query, int topK);
}
