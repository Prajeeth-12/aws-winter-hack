package com.blanketrun.collection.service;

import com.blanketrun.collection.dto.CollectionPointResponse;
import com.blanketrun.collection.dto.CreateCollectionPointRequest;
import com.blanketrun.common.dto.PageResponse;
import java.util.UUID;
import org.springframework.data.domain.Pageable;

public interface CollectionPointService {
    CollectionPointResponse create(CreateCollectionPointRequest request);

    CollectionPointResponse getById(UUID id);

    PageResponse<CollectionPointResponse> list(boolean activeOnly, String city, Pageable pageable);

    CollectionPointResponse assignManager(UUID id, UUID managerId);

    CollectionPointResponse updateStatus(UUID id, boolean active);
}
