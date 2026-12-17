package com.smartcampus.backend.library;

import com.smartcampus.backend.common.security.Phase8AccessService;
import com.smartcampus.backend.faculty.repository.FacultyRepository;
import com.smartcampus.backend.library.entity.*;
import com.smartcampus.backend.library.repository.BookCopyRepository;
import com.smartcampus.backend.library.repository.BookIssueRepository;
import com.smartcampus.backend.library.repository.BookRepository;
import com.smartcampus.backend.library.service.LibraryService;
import com.smartcampus.backend.student.repository.StudentRepository;
import com.smartcampus.backend.student.entity.Student;
import com.smartcampus.backend.student.entity.StudentStatus;
import com.smartcampus.backend.user.entity.Role;
import com.smartcampus.backend.user.entity.RoleName;
import com.smartcampus.backend.user.entity.User;
import com.smartcampus.backend.user.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class LibraryServiceTest {

    private BookRepository books;
    private BookCopyRepository copies;
    private BookIssueRepository issues;
    private UserRepository users;
    private StudentRepository students;
    private FacultyRepository faculty;
    private Phase8AccessService access;
    private LibraryService service;

    @BeforeEach
    void setUp() {
        books = mock(BookRepository.class);
        copies = mock(BookCopyRepository.class);
        issues = mock(BookIssueRepository.class);
        users = mock(UserRepository.class);
        students = mock(StudentRepository.class);
        faculty = mock(FacultyRepository.class);
        access = mock(Phase8AccessService.class);
        service = new LibraryService(books, copies, issues, users, students, faculty, access,
                Clock.fixed(Instant.parse("2026-12-13T00:00:00Z"), ZoneOffset.UTC),
                new BigDecimal("5.00"), 0);
    }

    @Test
    void returnCalculatesFineAtConfiguredRateAndReleasesCopy() {
        Book book = new Book();
        book.setId(5L);
        book.setIsbn("9780000000001");
        book.setTitle("Campus Systems");
        BookCopy copy = new BookCopy();
        copy.setId(10L);
        copy.setBook(book);
        copy.setAccessionNumber("ACC-10");
        copy.setCopyStatus(BookCopyStatus.ISSUED);
        User borrower = User.builder().id(20L).fullName("Student Name")
                .role(Role.builder().name(RoleName.STUDENT).build()).build();
        BookIssue issue = new BookIssue();
        issue.setId(1L);
        issue.setBookCopy(copy);
        issue.setBorrowerUser(borrower);
        issue.setIssueDate(LocalDate.of(2026, 12, 1));
        issue.setDueDate(LocalDate.of(2026, 12, 10));
        issue.setIssueStatus(BookIssueStatus.ISSUED);

        when(issues.findByIdForUpdate(1L)).thenReturn(Optional.of(issue));
        when(copies.findByIdForUpdate(10L)).thenReturn(Optional.of(copy));

        var response = service.returnBook(1L);

        assertEquals(new BigDecimal("15.00"), response.fineAmount());
        assertEquals(LocalDate.of(2026, 12, 13), response.returnDate());
        assertEquals(BookIssueStatus.RETURNED, issue.getIssueStatus());
        assertEquals(BookCopyStatus.AVAILABLE, copy.getCopyStatus());
    }

    @Test
    void issueRejectsUnavailableCopyWithoutWritingIssue() {
        Book book = new Book();
        book.setId(5L);
        book.setActive(true);
        BookCopy copy = new BookCopy();
        copy.setId(10L);
        copy.setBook(book);
        copy.setCopyStatus(BookCopyStatus.ISSUED);
        User borrower = User.builder().id(20L).fullName("Student Name").enabled(true)
                .accountNonLocked(true).role(Role.builder().name(RoleName.STUDENT).build()).build();
        Student student = new Student();
        student.setAcademicStatus(StudentStatus.ACTIVE);

        when(users.findById(20L)).thenReturn(Optional.of(borrower));
        when(students.findByUserId(20L)).thenReturn(Optional.of(student));
        when(copies.findByIdForUpdate(10L)).thenReturn(Optional.of(copy));

        assertThrows(com.smartcampus.backend.common.exception.ConflictException.class,
                () -> service.issueBook(new com.smartcampus.backend.library.dto.LibraryDtos.IssueRequest(
                        10L, 20L, LocalDate.of(2026, 12, 13), LocalDate.of(2026, 12, 20))));
        verify(issues, never()).save(any());
    }
}
