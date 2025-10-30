package com.ringme.superapp.api.helper;

import lombok.Getter;
import lombok.Setter;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.GrantedAuthority;

import java.util.Collection;

public class RingmeAuthenticationUser extends UsernamePasswordAuthenticationToken {

    @Setter
    @Getter
    private String appName = "mylumitel";
    public RingmeAuthenticationUser(Object principal, Object credentials, Collection<? extends GrantedAuthority> authorities) {
        super(principal, credentials, authorities);
    }
}
