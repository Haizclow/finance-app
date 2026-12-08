package com.financetracker.finance_tracker.controller;

import com.financetracker.finance_tracker.dto.SummaryResponse;
import com.financetracker.finance_tracker.dto.TransactionRequest;
import com.financetracker.finance_tracker.dto.TransactionResponse;
import com.financetracker.finance_tracker.entity.TransactionType;
import com.financetracker.finance_tracker.exception.InvalidDateRangeException;
import com.financetracker.finance_tracker.service.TransactionService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;


@RestController
@RequestMapping("/api/transaction")
@RequiredArgsConstructor
public class TransactionController {
    private final TransactionService service;

    @GetMapping
    public ResponseEntity<Page<TransactionResponse>> getAll
            (
                    Pageable pageable,
                    @RequestParam(required = false) TransactionType type,
                    @RequestParam(required = false) Long categoryId,
                    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
                    @RequestParam(required = false) LocalDate from,
                    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
                    @RequestParam(required = false) LocalDate to
            ) {
        if (from != null && to != null && from.isAfter(to)) { throw new InvalidDateRangeException("'From' date cannot go after 'to' date");}
        return ResponseEntity.ok(service.getAll(pageable, type, categoryId, from, to));
    }

    @GetMapping("/{id}")
    public ResponseEntity<TransactionResponse> getById(@PathVariable Long id) {
        return ResponseEntity.ok(service.getById(id));
    }

    @PostMapping
    public ResponseEntity<TransactionResponse> create(@Valid @RequestBody TransactionRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.create(request));
    }

    @PutMapping("/{id}")
    public ResponseEntity<TransactionResponse> update(@Valid @RequestBody TransactionRequest request, @PathVariable Long id) {
        return ResponseEntity.ok(service.update(id, request));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        service.delete(id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/summary")
    public ResponseEntity<SummaryResponse> summary() {
        return ResponseEntity.ok(service.financeSummary());
    }

}
