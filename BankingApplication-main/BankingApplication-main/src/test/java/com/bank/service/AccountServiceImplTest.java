package com.bank.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.lang.reflect.Method;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.transaction.annotation.Transactional;

import com.bank.dao.AccountDAO;
import com.bank.dao.TransactionDAO;
import com.bank.dao.UserDAO;
import com.bank.entity.Account;
import com.bank.entity.Transaction;
import com.bank.exception.BankingException;
import com.bank.exception.ErrorCode;

@ExtendWith(MockitoExtension.class)
class AccountServiceImplTest {

    @Mock private AccountDAO accountDAO;
    @Mock private UserDAO userDAO;
    @Mock private TransactionDAO transactionDAO;
    @InjectMocks private AccountServiceImpl service;

    @Test
    void createAccountUsesProvidedPasswordAndCreatesUserAndAccountTogether() {
        Account account = new Account();
        account.setAccountHolderName("Asha Rao");
        account.setEmail("asha@example.test");
        when(userDAO.createUser("Asha Rao", "asha@example.test", "secret", "CUSTOMER")).thenReturn(42);
        when(accountDAO.createAccount(account)).thenReturn(true);

        service.createAccount(account, "secret");

        assertEquals(42, account.getUserId());
        verify(accountDAO).createAccount(account);
    }

    @Test
    void depositUsesAtomicCreditAndRequiresTransactionRecord() {
        when(accountDAO.findById(10)).thenReturn(account(10, 100));
        when(accountDAO.creditBalance(10, 25)).thenReturn(true);
        when(transactionDAO.addTransaction(any(Transaction.class))).thenReturn(false);

        BankingException error = assertThrows(BankingException.class, () -> service.deposit(10, 25));

        assertEquals(ErrorCode.TRANSFER_FAILED, error.getErrorCode());
        verify(accountDAO).creditBalance(10, 25);
    }

    @Test
    void transferUsesConditionalDebitAndAtomicCredit() {
        when(accountDAO.findById(10)).thenReturn(account(10, 100));
        when(accountDAO.findById(20)).thenReturn(account(20, 5));
        when(accountDAO.debitBalance(10, 30)).thenReturn(true);
        when(accountDAO.creditBalance(20, 30)).thenReturn(true);
        when(transactionDAO.addTransaction(any(Transaction.class))).thenReturn(true);

        service.transfer(10, 20, 30);

        verify(accountDAO).debitBalance(10, 30);
        verify(accountDAO).creditBalance(20, 30);
        verify(transactionDAO).addTransaction(any(Transaction.class));
    }

    @Test
    void transferRejectsSameAccountWithoutDatabaseChanges() {
        BankingException error = assertThrows(BankingException.class, () -> service.transfer(10, 10, 30));

        assertEquals(ErrorCode.INVALID_TRANSFER, error.getErrorCode());
        verify(accountDAO, never()).debitBalance(10, 30);
        verify(transactionDAO, never()).addTransaction(any(Transaction.class));
    }

    @Test
    void balanceMutationsAreTransactional() throws ReflectiveOperationException {
        assertTransactional("createAccount", Account.class, String.class);
        assertTransactional("deposit", int.class, double.class);
        assertTransactional("withdraw", int.class, double.class);
        assertTransactional("transfer", int.class, int.class, double.class);
    }

    private static Account account(int accountNo, double balance) {
        Account account = new Account();
        account.setAccountNo(accountNo);
        account.setBalance(balance);
        return account;
    }

    private static void assertTransactional(String name, Class<?>... parameterTypes)
            throws ReflectiveOperationException {
        Method method = AccountServiceImpl.class.getMethod(name, parameterTypes);
        assertTrue(method.isAnnotationPresent(Transactional.class), method.getName());
    }
}
