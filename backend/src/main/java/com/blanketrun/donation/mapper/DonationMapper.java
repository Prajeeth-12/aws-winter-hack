package com.blanketrun.donation.mapper;

import com.blanketrun.donation.dto.DonationItemResponse;
import com.blanketrun.donation.dto.DonationResponse;
import com.blanketrun.donation.entity.Donation;
import com.blanketrun.donation.entity.DonationItem;
import org.springframework.stereotype.Component;

@Component
public class DonationMapper {

    public DonationResponse toResponse(Donation donation) {
        return new DonationResponse(
                donation.getId(),
                donation.getCollectionPoint().getId(),
                donation.getCollectionPoint().getName(),
                donation.getRecordedBy().getId(),
                donation.getRecordedBy().getFullName(),
                donation.getDonorName(),
                donation.getDonorPhone(),
                donation.getNotes(),
                donation.getReceivedAt(),
                donation.getItems().stream().map(this::toItemResponse).toList(),
                donation.getCreatedAt()
        );
    }

    private DonationItemResponse toItemResponse(DonationItem item) {
        return new DonationItemResponse(
                item.getId(),
                item.getCategory().getId(),
                item.getCategory().getCode(),
                item.getCategory().getName(),
                item.getItemName(),
                item.getSize(),
                item.getCondition(),
                item.getQuantity(),
                item.getPhotoUrl()
        );
    }
}
