package com.sysloto.app.infrastructure.web.dto;

import com.sysloto.app.domain.seller.Seller;
import com.sysloto.app.infrastructure.web.SellerInitials;

public record SellerDTO(
        Long sellerId,
        String name,
        String lastname,
        double factor,
        String initials
) {
    public static SellerDTO fromEntity(Seller seller) {
        return new SellerDTO(
                seller.getSellerId(),
                seller.getName(),
                seller.getLastname(),
                seller.getFactor().doubleValue(),
                SellerInitials.from(seller));
    }
}
