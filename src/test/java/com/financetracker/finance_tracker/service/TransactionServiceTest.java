package com.financetracker.finance_tracker.service;

import com.financetracker.finance_tracker.dto.SummaryResponse;
import com.financetracker.finance_tracker.dto.TransactionRequest;
import com.financetracker.finance_tracker.dto.TransactionResponse;
import com.financetracker.finance_tracker.entity.Category;
import com.financetracker.finance_tracker.entity.Transaction;
import com.financetracker.finance_tracker.exception.ResourceNotFoundException;
import com.financetracker.finance_tracker.repository.CategoryRepository;
import com.financetracker.finance_tracker.repository.TransactionRepository;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Mockito;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static com.financetracker.finance_tracker.entity.TransactionType.EXPENSE;
import static com.financetracker.finance_tracker.entity.TransactionType.INCOME;
import static org.mockito.ArgumentMatchers.any;

@ExtendWith(MockitoExtension.class)
public class TransactionServiceTest {

    @InjectMocks
    private TransactionService transactionService;
    @Mock
    private CategoryRepository categoryRepository;
    @Mock
    private TransactionRepository transactionRepository;


    @Test
    void getById_shouldReturnTransaction_whenTransactionExists() {
        Transaction transaction = new Transaction();
        Category category = new Category();

        ReflectionTestUtils.setField(category, "id", 1L);
        category.setName("Еда");

        ReflectionTestUtils.setField(transaction, "id", 1L);
        transaction.setAmount(BigDecimal.valueOf(100));
        transaction.setCategory(category);
        transaction.setDescription("smth");
        transaction.setDate(LocalDate.now());
        transaction.setType(EXPENSE);

        Mockito.when(transactionRepository.findById(1L)).thenReturn(Optional.of(transaction));

        TransactionResponse transactionResponse = transactionService.getById(1L);

        Assertions.assertEquals(1L, transactionResponse.getId());
        Assertions.assertEquals("Еда", transactionResponse.getCategoryName());


    }

    @Test
    void getById_shouldThrowResourceNotFoundException_whenTransactionGetByIdIsNull() {

        Mockito.when(transactionRepository.findById(1L)).thenReturn(Optional.empty());

        Assertions.assertThrows(ResourceNotFoundException.class, () -> {
            transactionService.getById(1L);
        });
    }

    @Test
    void delete_shouldDeleteTransaction_whenItExists() {
        Transaction transaction = new Transaction();
        Category category = new Category();

        ReflectionTestUtils.setField(category, "id", 1L);
        category.setName("Еда");

        ReflectionTestUtils.setField(transaction, "id", 1L);
        transaction.setAmount(BigDecimal.valueOf(100));
        transaction.setCategory(category);
        transaction.setDescription("smth");
        transaction.setDate(LocalDate.now());
        transaction.setType(EXPENSE);

        Mockito.when(transactionRepository.findById(1L)).thenReturn(Optional.of(transaction));

        transactionService.delete(1L);

        Mockito.verify(transactionRepository, Mockito.times(1)).delete(transaction);


    }

    @Test
    void delete_shouldThrowRNFE_whenTransactionNotFound() {

        Mockito.when(transactionRepository.findById(1L)).thenReturn(Optional.empty());

        Assertions.assertThrows(ResourceNotFoundException.class, () -> {
            transactionService.delete(1L);
        });

        Mockito.verify(transactionRepository, Mockito.never()).delete(any(Transaction.class));

    }

    @Test
    void getAll_shouldUseBothFilters_whenTypeAndCategoryGiven() {
        Pageable pageable = PageRequest.of(0, 10);

        Mockito.when(transactionRepository.findByTypeAndCategoryId(EXPENSE, 1L, pageable))
            .thenReturn(Page.empty());

        transactionService.getAll(pageable, EXPENSE, 1L);

        Mockito.verify(transactionRepository, Mockito.times(1)).findByTypeAndCategoryId(EXPENSE, 1L, pageable);
        Mockito.verify(transactionRepository, Mockito.never()).findByType(any(), any());
        Mockito.verify(transactionRepository, Mockito.never()).findByCategoryId(any(), any());
        Mockito.verify(transactionRepository, Mockito.never()).findAll(any(Pageable.class));
    }

    @Test
    void getAll_shouldUseOnlyTypeFilter_whenOnlyTypeIsGiven() {
        Pageable pageable = PageRequest.of(0, 10);

        Mockito.when(transactionRepository.findByType(EXPENSE, pageable)).thenReturn(Page.empty());

        transactionService.getAll(pageable, EXPENSE, null);

        Mockito.verify(transactionRepository, Mockito.times(1)).findByType(EXPENSE, pageable);
        Mockito.verify(transactionRepository, Mockito.never()).findByTypeAndCategoryId(any(), any(), any());
        Mockito.verify(transactionRepository, Mockito.never()).findByCategoryId(any(), any());
        Mockito.verify(transactionRepository, Mockito.never()).findAll(any(Pageable.class));

    }

    @Test
    void getAll_shouldUseOnlyCategoryIdFilter_whenOnlyCategoryIdIsGiven() {
        Pageable pageable = PageRequest.of(0, 10);

        Mockito.when(transactionRepository.findByCategoryId(1L, pageable)).thenReturn(Page.empty());

        transactionService.getAll(pageable, null, 1L);

        Mockito.verify(transactionRepository, Mockito.times(1)).findByCategoryId(1L, pageable);
        Mockito.verify(transactionRepository, Mockito.never()).findByTypeAndCategoryId(any(), any(), any());
        Mockito.verify(transactionRepository, Mockito.never()).findByType(any(), any());
        Mockito.verify(transactionRepository, Mockito.never()).findAll(any(Pageable.class));

    }


    @Test
    void getAll_shouldReturnEverything_whenNoFiltersAreUsed() {
        Pageable pageable = PageRequest.of(0, 10);

        Mockito.when(transactionRepository.findAll(pageable)).thenReturn(Page.empty());

        transactionService.getAll(pageable, null, null);

        Mockito.verify(transactionRepository, Mockito.times(1)).findAll(pageable);
        Mockito.verify(transactionRepository, Mockito.never()).findByTypeAndCategoryId(any(), any(), any());
        Mockito.verify(transactionRepository, Mockito.never()).findByType(any(), any());
        Mockito.verify(transactionRepository, Mockito.never()).findByCategoryId(any(), any());
    }

    @Test
    void getAll_shouldReturnCorrectDataOfThePage_whenItsCalled () {
        Pageable pageable = PageRequest.of(0,1);
        Transaction transaction = new Transaction();
        Category category = new Category();

        ReflectionTestUtils.setField(category, "id", 1L);
        category.setName("Еда");

        ReflectionTestUtils.setField(transaction, "id", 1L);
        transaction.setAmount(BigDecimal.valueOf(100));
        transaction.setCategory(category);
        transaction.setDescription("smth");
        transaction.setDate(LocalDate.of(2026, 11, 26));
        transaction.setType(EXPENSE);

        Mockito.when(transactionRepository.findAll(pageable)).thenReturn(new PageImpl<>(List.of(transaction), pageable,1));

        Page<TransactionResponse> result = transactionService.getAll(pageable, null,null);

        TransactionResponse actual = result.getContent().get(0);
        Assertions.assertEquals( 1L, actual.getId());
        Assertions.assertEquals( BigDecimal.valueOf(100), actual.getAmount());
        Assertions.assertEquals("Еда", actual.getCategoryName());
        Assertions.assertEquals("smth", actual.getDescription());
        Assertions.assertEquals(LocalDate.of(2026, 11, 26), actual.getDate());
        Assertions.assertEquals(EXPENSE, actual.getType());
        Assertions.assertEquals(0, result.getNumber());
        Assertions.assertEquals(1, result.getSize());
        Assertions.assertEquals(1, result.getTotalElements());
    }

    @Test
    void update_shouldUpdateAndSave_whenTransactionAndCategoryExists() {
        Category newCategory = new Category();
        Transaction existingTransaction = new Transaction();
        TransactionRequest request = new TransactionRequest();

        ReflectionTestUtils.setField(newCategory, "id", 2L);

        ReflectionTestUtils.setField(existingTransaction, "id", 1L);

        ReflectionTestUtils.setField(request, "categoryId", newCategory.getId());

        Mockito.when(transactionRepository.findById(existingTransaction.getId())).thenReturn(Optional.of(existingTransaction));
        Mockito.when(categoryRepository.findById(newCategory.getId())).thenReturn(Optional.of(newCategory));
        Mockito.when(transactionRepository.save(any(Transaction.class))).thenReturn(existingTransaction);

        TransactionResponse response = transactionService.update(existingTransaction.getId(), request);

        Assertions.assertEquals(1L, response.getId());
        Assertions.assertEquals(2L, response.getCategoryId());

        Mockito.verify(transactionRepository).save(existingTransaction);
    }

    @Test
    void update_shouldThrowException_whenTransactionExistsAndCategoryNotExist() {
        Transaction existingTransaction = new Transaction();
        TransactionRequest request = new TransactionRequest();

        ReflectionTestUtils.setField(existingTransaction, "id", 1L);

        ReflectionTestUtils.setField(request, "categoryId", 2L);

        Mockito.when(transactionRepository.findById(existingTransaction.getId())).thenReturn(Optional.of(existingTransaction));
        Mockito.when(categoryRepository.findById(2L)).thenReturn(Optional.empty());

        Assertions.assertThrows(ResourceNotFoundException.class, () -> {
            transactionService.update(existingTransaction.getId(), request);
        });

        Mockito.verify(transactionRepository, Mockito.never()).save(any(Transaction.class));
    }

    @Test
    void update_shouldThrowException_whenTransactionNotExist() {
        TransactionRequest request = new TransactionRequest();

        Mockito.when(transactionRepository.findById(1L)).thenReturn(Optional.empty());

        Assertions.assertThrows(ResourceNotFoundException.class, () -> {
            transactionService.update(1L, request);
        });

        Mockito.verify(transactionRepository, Mockito.never()).save(any(Transaction.class));
    }

    @Test
    void financeSummary_shouldReturnCorrectBalance_whenUsed() {
        Mockito.when(transactionRepository.sumAmountByType(INCOME)).thenReturn(new BigDecimal("127.75"));
        Mockito.when(transactionRepository.sumAmountByType(EXPENSE)).thenReturn(new BigDecimal("40.25"));

        SummaryResponse summary = transactionService.financeSummary();

        Assertions.assertEquals(new BigDecimal("127.75"), summary.getTotalIncome());
        Assertions.assertEquals(new BigDecimal("40.25"), summary.getTotalExpense());
        Assertions.assertEquals(new BigDecimal("87.50"), summary.getBalance());

        Mockito.verify(transactionRepository, Mockito.times(2)).sumAmountByType(any());
        Mockito.verify(transactionRepository).sumAmountByType(INCOME);
        Mockito.verify(transactionRepository).sumAmountByType(EXPENSE);
    }

    @Test
    void financeSummary_shouldReturnZeros_whenBothSumsAreNull() {

        Mockito.when(transactionRepository.sumAmountByType(INCOME)).thenReturn(null);
        Mockito.when(transactionRepository.sumAmountByType(EXPENSE)).thenReturn(null);

        SummaryResponse sum = transactionService.financeSummary();

        Assertions.assertEquals(BigDecimal.ZERO, sum.getTotalIncome());
        Assertions.assertEquals(BigDecimal.ZERO, sum.getTotalExpense());
        Assertions.assertEquals(BigDecimal.ZERO, sum.getBalance());
    }

    @Test
    void financeSummary_shouldReturnCorrectBalance_whenEXPENSEisNull() {
        Mockito.when(transactionRepository.sumAmountByType(INCOME)).thenReturn(new BigDecimal("50.00"));
        Mockito.when(transactionRepository.sumAmountByType(EXPENSE)).thenReturn(null);

        SummaryResponse sum = transactionService.financeSummary();

        Assertions.assertEquals(new BigDecimal("50.00"), sum.getTotalIncome());
        Assertions.assertEquals(BigDecimal.ZERO, sum.getTotalExpense());
        Assertions.assertEquals(new BigDecimal("50.00"), sum.getBalance());
    }
}
