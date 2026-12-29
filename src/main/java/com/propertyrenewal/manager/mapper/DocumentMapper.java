package com.propertyrenewal.manager.mapper;

import com.propertyrenewal.manager.dto.response.DocumentStatusResponse;
import com.propertyrenewal.manager.entity.Document;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(config = MapStructConfiguration.class)
public interface DocumentMapper {

    @Mapping(source = "documentType.label", target = "label")
    @Mapping(target = "submitted", constant = "true")
    @Mapping(source = "id", target = "documentId")
    @Mapping(source = "modifiedBy", target = "uploadedBy")
    @Mapping(source = "modifiedAt", target = "uploadedAt")
    DocumentStatusResponse toStatusResponse(Document document);
}
