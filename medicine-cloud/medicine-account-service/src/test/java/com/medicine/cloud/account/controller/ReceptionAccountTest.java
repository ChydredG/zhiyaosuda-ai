package com.medicine.cloud.account.controller;

import com.medicine.cloud.account.entity.AdminUserEntity;
import com.medicine.cloud.account.mapper.AdminUserMapper;
import com.medicine.cloud.account.service.AccountService;
import com.medicine.cloud.common.exception.BusinessException;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class ReceptionAccountTest {
    private final AdminUserMapper admins = mock(AdminUserMapper.class);
    private final InternalAccountController endpoint = new InternalAccountController(
            new AccountService(null, admins, null, null, null, null));

    private AdminUserEntity operator(int status) {
        AdminUserEntity row = new AdminUserEntity();
        row.setId(20L);
        row.setStatus(status);
        return row;
    }

    @Test
    void enabledOperatorReturnsOnlyAnAcknowledgement() {
        when(admins.selectActiveById(20L)).thenReturn(operator(1));
        assertTrue(endpoint.activeAdmin(20L));
        verify(admins).selectActiveById(20L);
        verifyNoMoreInteractions(admins);
    }

    @Test
    void revocationAppliesOnTheNextOperation() {
        when(admins.selectActiveById(20L)).thenReturn(operator(1), operator(0));
        assertTrue(endpoint.activeAdmin(20L));
        assertThrows(BusinessException.class, () -> endpoint.activeAdmin(20L));
    }

    @Test
    void missingOrDeletedOperatorCannotServe() {
        when(admins.selectActiveById(20L)).thenReturn(null);
        assertThrows(BusinessException.class, () -> endpoint.activeAdmin(20L));
    }
}
