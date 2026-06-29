package com.example.clean.security;

import com.example.clean.domain.Contractor;
import com.example.clean.mapper.ContractorMapper;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

@Service
public class ContractorUserDetailsService implements UserDetailsService {

    private final ContractorMapper contractorMapper;

    public ContractorUserDetailsService(ContractorMapper contractorMapper) {
        this.contractorMapper = contractorMapper;
    }

    @Override
    public UserDetails loadUserByUsername(String username) throws UsernameNotFoundException {
        Contractor contractor = contractorMapper.findByUsername(username);
        if (contractor == null) {
            throw new UsernameNotFoundException("User not found: " + username);
        }
        return new ContractorUserDetails(contractor);
    }
}
