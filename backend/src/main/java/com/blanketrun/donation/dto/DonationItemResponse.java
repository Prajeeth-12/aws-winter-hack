package com.blanketrun.donation.dto;

import com.blanketrun.inventory.entity.ItemCondition;
import java.util.UUID;

public record DonationItemResponse(
        UUID id,
        UUID categoryId,
        String categoryCode,
        String categoryName,
        String itemName,
        String size,
        ItemCondition condition,
        int quantity,
        String photoUrl
) {
}
