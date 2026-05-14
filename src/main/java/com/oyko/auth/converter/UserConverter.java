package com.oyko.auth.converter;

import com.oyko.auth.data.model.UserModel;
import com.oyko.auth.domain.entity.User;
import org.springframework.stereotype.Component;

@Component
public class UserConverter {

    public User toDomain(UserModel model) {
        return new User(
            model.getId(),
            model.getEmail(),
            model.getFirstName(),
            model.getLastName(),
            model.getMonthlyIncomeCents(),
            model.getSavingsGoalCents(),
            model.getManagementMode(),
            model.isOnboardingCompleted(),
            model.getCreatedAt()
        );
    }
}
