package com.smartcampus.backend.library.dto;

import com.smartcampus.backend.library.entity.BookCopyStatus;
import com.smartcampus.backend.library.entity.BookIssueStatus;
import com.smartcampus.backend.user.entity.RoleName;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public final class LibraryDtos {
    private LibraryDtos() { }

    public record BookRequest(
            @NotBlank @Size(max = 20) String isbn,
            @NotBlank @Size(max = 200) String title,
            @NotBlank @Size(max = 150) String author,
            @Size(max = 150) String publisher,
            @NotBlank @Size(max = 80) String category,
            Integer publicationYear,
            @Size(max = 40) String edition
    ) { }

    public record CopyRequest(
            @NotBlank @Size(max = 50) String accessionNumber,
            @Size(max = 60) String shelfLocation
    ) { }

    public record CopyStatusRequest(@NotNull BookCopyStatus status) { }

    public record IssueRequest(
            @NotNull Long copyId,
            @NotNull Long borrowerUserId,
            @NotNull LocalDate issueDate,
            @NotNull LocalDate dueDate
    ) { }

    public record BorrowerResponse(Long userId, String name, String identifier, RoleName role) { }

    public record BookResponse(
            Long id,
            String isbn,
            String title,
            String author,
            String publisher,
            String category,
            Integer publicationYear,
            String edition,
            boolean active,
            long totalCopies,
            long availableCopies,
            long issuedCopies
    ) { }

    public record CopyResponse(
            Long id,
            Long bookId,
            String accessionNumber,
            String shelfLocation,
            BookCopyStatus status
    ) { }

    public record IssueResponse(
            Long id,
            Long copyId,
            String accessionNumber,
            String isbn,
            String title,
            Long borrowerUserId,
            String borrowerName,
            RoleName borrowerRole,
            Long issuedByUserId,
            LocalDate issueDate,
            LocalDate dueDate,
            LocalDate returnDate,
            BookIssueStatus status,
            BigDecimal fineAmount,
            boolean finePaid,
            boolean overdue
    ) { }

    public record LibraryReport(
            long titles,
            long totalCopies,
            long availableCopies,
            long issuedCopies,
            long overdueIssues,
            BigDecimal finesCollected,
            BigDecimal finesPending
    ) { }
}
