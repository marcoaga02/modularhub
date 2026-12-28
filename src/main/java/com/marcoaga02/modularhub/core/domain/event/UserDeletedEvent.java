package com.marcoaga02.modularhub.core.domain.event;

import com.marcoaga02.modularhub.core.domain.model.User;

public record UserDeletedEvent(User user) {
}
