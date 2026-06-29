package com.example.clean.security;

import com.example.clean.domain.Contractor;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import java.util.Collection;
import java.util.List;

public class ContractorUserDetails implements UserDetails {

    private final Contractor contractor;

    public ContractorUserDetails(Contractor contractor) {
        this.contractor = contractor;
    }

    public long getContractorId() {
        return contractor.getId();
    }

    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        return List.of(new SimpleGrantedAuthority("ROLE_USER"));
    }

    @Override
    public String getPassword() {
        return contractor.getPasswordHash();
    }

    @Override
    public String getUsername() {
        return contractor.getUsername();
    }
}
