package com.oyko.patrimony.converter;

import com.oyko.patrimony.data.model.InvestmentModel;
import com.oyko.patrimony.domain.entity.AssetType;
import com.oyko.patrimony.domain.entity.Investment;
import org.springframework.stereotype.Component;

@Component
public class InvestmentConverter {

    public Investment toDomain(InvestmentModel model) {
        return new Investment(
            model.getId(),
            model.getUserId(),
            model.getName(),
            AssetType.valueOf(model.getAssetType()),
            model.getDescription(),
            model.getPurchaseDate(),
            model.getPurchaseAmountCents(),
            model.getCurrentValueCents(),
            model.getTicker(),
            model.getPlatform(),
            model.getQuantity(),
            model.getPurchasePricePerUnitCents(),
            model.getNotes(),
            model.getCreatedAt()
        );
    }
}
