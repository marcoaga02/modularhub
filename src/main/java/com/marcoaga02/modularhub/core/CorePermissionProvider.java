package com.marcoaga02.modularhub.core;

import com.marcoaga02.modularhub.core.util.constant.CorePermissions;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class CorePermissionProvider implements PermissionProvider {

    @Override
    public String getNamespace() {
        return CorePermissions.NAMESPACE;
    }

    @Override
    public List<String> getPermissions() {
        return List.of(
                CorePermissions.ROLE_MANAGEMENT
        );
    }
}
