package com.smartcampus.backend.library.service;

import com.smartcampus.backend.common.dto.PagedResponse;
import com.smartcampus.backend.common.exception.ConflictException;
import com.smartcampus.backend.common.exception.ForbiddenOperationException;
import com.smartcampus.backend.common.exception.ResourceNotFoundException;
import com.smartcampus.backend.common.security.Phase8AccessService;
import com.smartcampus.backend.faculty.entity.EmploymentStatus;
import com.smartcampus.backend.faculty.repository.FacultyRepository;
import com.smartcampus.backend.library.dto.LibraryDtos.*;
import com.smartcampus.backend.library.entity.*;
import com.smartcampus.backend.library.repository.BookCopyRepository;
import com.smartcampus.backend.library.repository.BookIssueRepository;
import com.smartcampus.backend.library.repository.BookRepository;
import com.smartcampus.backend.student.entity.StudentStatus;
import com.smartcampus.backend.student.repository.StudentRepository;
import com.smartcampus.backend.user.entity.RoleName;
import com.smartcampus.backend.user.entity.User;
import com.smartcampus.backend.user.repository.UserRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Locale;
import java.util.Comparator;

@Service
public class LibraryService {

    private final BookRepository books;
    private final BookCopyRepository copies;
    private final BookIssueRepository issues;
    private final UserRepository users;
    private final StudentRepository students;
    private final FacultyRepository faculty;
    private final Phase8AccessService access;
    private final Clock clock;
    private final BigDecimal finePerDay;
    private final int graceDays;

    public LibraryService(
            BookRepository books,
            BookCopyRepository copies,
            BookIssueRepository issues,
            UserRepository users,
            StudentRepository students,
            FacultyRepository faculty,
            Phase8AccessService access,
            Clock clock,
            @Value("${app.library.fine-per-day:5.00}") BigDecimal finePerDay,
            @Value("${app.library.grace-days:0}") int graceDays
    ) {
        this.books = books;
        this.copies = copies;
        this.issues = issues;
        this.users = users;
        this.students = students;
        this.faculty = faculty;
        this.access = access;
        this.clock = clock;
        this.finePerDay = finePerDay;
        this.graceDays = graceDays;
        if (finePerDay.signum() < 0 || graceDays < 0) {
            throw new IllegalArgumentException("Library fine settings cannot be negative.");
        }
    }

    @Transactional(readOnly = true)
    public PagedResponse<BookResponse> searchBooks(
            String search, String category, Boolean availableOnly, Pageable pageable
    ) {
        requireReader();
        boolean manager = isManager();
        Specification<Book> specification = (root, query, cb) -> {
            var predicates = new java.util.ArrayList<jakarta.persistence.criteria.Predicate>();
            if (!manager) predicates.add(cb.isTrue(root.get("active")));
            if (category != null && !category.isBlank()) {
                predicates.add(cb.equal(cb.lower(root.get("category")), category.trim().toLowerCase(Locale.ROOT)));
            }
            if (search != null && !search.isBlank()) {
                String needle = "%" + search.trim().toLowerCase(Locale.ROOT) + "%";
                predicates.add(cb.or(
                        cb.like(cb.lower(root.get("title")), needle),
                        cb.like(cb.lower(root.get("author")), needle),
                        cb.like(cb.lower(root.get("isbn")), needle),
                        cb.like(cb.lower(root.get("category")), needle)
                ));
            }
            if (Boolean.TRUE.equals(availableOnly)) {
                var subquery = query.subquery(Long.class);
                var copy = subquery.from(BookCopy.class);
                subquery.select(cb.literal(1L));
                subquery.where(
                        cb.equal(copy.get("book").get("id"), root.get("id")),
                        cb.equal(copy.get("copyStatus"), BookCopyStatus.AVAILABLE)
                );
                predicates.add(cb.exists(subquery));
            }
            return cb.and(predicates.toArray(jakarta.persistence.criteria.Predicate[]::new));
        };
        return PagedResponse.from(books.findAll(specification, pageable).map(this::bookResponse));
    }

    @Transactional(readOnly = true)
    public BookResponse getBook(Long id) {
        requireReader();
        Book book = requireBook(id);
        if (!book.isActive() && !isManager()) throw new ResourceNotFoundException("Book was not found.");
        return bookResponse(book);
    }

    @Transactional
    public BookResponse createBook(BookRequest request) {
        requireManager();
        String isbn = request.isbn().trim();
        if (books.findByIsbn(isbn).isPresent()) throw new ConflictException("ISBN is already registered.");
        Book book = new Book();
        applyBookRequest(book, request);
        book.setActive(true);
        return bookResponse(books.save(book));
    }

    @Transactional
    public BookResponse updateBook(Long id, BookRequest request) {
        requireManager();
        Book book = requireBook(id);
        if (books.existsByIsbnIgnoreCaseAndIdNot(request.isbn().trim(), id)) {
            throw new ConflictException("ISBN is already registered.");
        }
        applyBookRequest(book, request);
        return bookResponse(book);
    }

    @Transactional
    public BookResponse setBookActive(Long id, boolean active) {
        requireManager();
        Book book = requireBook(id);
        book.setActive(active);
        return bookResponse(book);
    }

    @Transactional(readOnly = true)
    public List<CopyResponse> listCopies(Long bookId) {
        requireReader();
        Book book = requireBook(bookId);
        if (!book.isActive() && !isManager()) throw new ResourceNotFoundException("Book was not found.");
        return copies.findByBookId(bookId).stream().map(this::copyResponse).toList();
    }

    @Transactional(readOnly = true)
    public List<BorrowerResponse> borrowers(String search) {
        requireManager();
        String needle = search == null ? "" : search.trim().toLowerCase(Locale.ROOT);
        List<BorrowerResponse> studentBorrowers = students.findAll().stream()
                .filter(item -> item.getAcademicStatus() == StudentStatus.ACTIVE)
                .filter(item -> item.getUser().isEnabled() && item.getUser().isAccountNonLocked())
                .filter(item -> needle.isEmpty()
                        || item.getUser().getFullName().toLowerCase(Locale.ROOT).contains(needle)
                        || item.getEnrollmentNumber().toLowerCase(Locale.ROOT).contains(needle))
                .map(item -> new BorrowerResponse(item.getUser().getId(), item.getUser().getFullName(),
                        item.getEnrollmentNumber(), RoleName.STUDENT)).toList();
        List<BorrowerResponse> facultyBorrowers = faculty.findAll().stream()
                .filter(item -> item.getEmploymentStatus() == EmploymentStatus.ACTIVE)
                .filter(item -> item.getUser().isEnabled() && item.getUser().isAccountNonLocked())
                .filter(item -> needle.isEmpty()
                        || item.getUser().getFullName().toLowerCase(Locale.ROOT).contains(needle)
                        || item.getEmployeeCode().toLowerCase(Locale.ROOT).contains(needle))
                .map(item -> new BorrowerResponse(item.getUser().getId(), item.getUser().getFullName(),
                        item.getEmployeeCode(), RoleName.FACULTY)).toList();
        return java.util.stream.Stream.concat(studentBorrowers.stream(), facultyBorrowers.stream())
                .sorted(Comparator.comparing(BorrowerResponse::name)).toList();
    }

    @Transactional
    public CopyResponse addCopy(Long bookId, CopyRequest request) {
        requireManager();
        Book book = requireBook(bookId);
        if (copies.findByAccessionNumberIgnoreCase(request.accessionNumber().trim()).isPresent()) {
            throw new ConflictException("Accession number is already registered.");
        }
        BookCopy copy = new BookCopy();
        copy.setBook(book);
        copy.setAccessionNumber(request.accessionNumber().trim());
        copy.setShelfLocation(trimToNull(request.shelfLocation()));
        copy.setCopyStatus(BookCopyStatus.AVAILABLE);
        return copyResponse(copies.save(copy));
    }

    @Transactional
    public CopyResponse updateCopyStatus(Long bookId, Long copyId, CopyStatusRequest request) {
        requireManager();
        BookCopy copy = copies.findById(copyId)
                .filter(item -> item.getBook().getId().equals(bookId))
                .orElseThrow(() -> new ResourceNotFoundException("Book copy was not found."));
        if (copy.getCopyStatus() == BookCopyStatus.ISSUED || request.status() == BookCopyStatus.ISSUED) {
            throw new ConflictException("Issued copy status can only be changed through issue or return.");
        }
        copy.setCopyStatus(request.status());
        return copyResponse(copy);
    }

    @Transactional(readOnly = true)
    public PagedResponse<IssueResponse> listIssues(BookIssueStatus status, Long borrowerUserId, Pageable pageable) {
        requireManager();
        Specification<BookIssue> specification = (root, query, cb) -> {
            var predicates = new java.util.ArrayList<jakarta.persistence.criteria.Predicate>();
            if (status != null) predicates.add(cb.equal(root.get("issueStatus"), status));
            if (borrowerUserId != null) predicates.add(cb.equal(root.get("borrowerUser").get("id"), borrowerUserId));
            return cb.and(predicates.toArray(jakarta.persistence.criteria.Predicate[]::new));
        };
        return PagedResponse.from(issues.findAll(specification, pageable).map(this::issueResponse));
    }

    @Transactional
    public IssueResponse issueBook(IssueRequest request) {
        requireManager();
        if (request.dueDate().isBefore(request.issueDate())) {
            throw new ConflictException("Due date must be on or after the issue date.");
        }
        LocalDate today = LocalDate.now(clock);
        if (request.issueDate().isAfter(today) || request.dueDate().isBefore(today)) {
            throw new ConflictException("Issue date cannot be in the future or due date in the past.");
        }
        User borrower = users.findById(request.borrowerUserId())
                .orElseThrow(() -> new ResourceNotFoundException("Borrower was not found."));
        requireEligibleBorrower(borrower);
        BookCopy copy = copies.findByIdForUpdate(request.copyId())
                .orElseThrow(() -> new ResourceNotFoundException("Book copy was not found."));
        if (!copy.getBook().isActive()) throw new ConflictException("Inactive books cannot be issued.");
        if (copy.getCopyStatus() != BookCopyStatus.AVAILABLE) {
            throw new ConflictException("Book copy is not available for issue.");
        }
        copy.setCopyStatus(BookCopyStatus.ISSUED);
        BookIssue issue = new BookIssue();
        issue.setBookCopy(copy);
        issue.setBorrowerUser(borrower);
        issue.setIssuedByUser(users.findById(access.userId())
                .orElseThrow(() -> new ResourceNotFoundException("Current user was not found.")));
        issue.setIssueDate(request.issueDate());
        issue.setDueDate(request.dueDate());
        issue.setIssueStatus(BookIssueStatus.ISSUED);
        issue.setFineAmount(BigDecimal.ZERO);
        issue.setFinePaid(false);
        return issueResponse(issues.save(issue));
    }

    @Transactional
    public IssueResponse returnBook(Long issueId) {
        requireManager();
        BookIssue issue = issues.findByIdForUpdate(issueId)
                .orElseThrow(() -> new ResourceNotFoundException("Book issue was not found."));
        if (issue.getIssueStatus() == BookIssueStatus.RETURNED) {
            throw new ConflictException("This book has already been returned.");
        }
        BookCopy copy = copies.findByIdForUpdate(issue.getBookCopy().getId())
                .orElseThrow(() -> new ResourceNotFoundException("Book copy was not found."));
        LocalDate returnedAt = LocalDate.now(clock);
        long overdueDays = Math.max(0, ChronoUnit.DAYS.between(
                issue.getDueDate().plusDays(graceDays), returnedAt));
        issue.setFineAmount(finePerDay.multiply(BigDecimal.valueOf(overdueDays)));
        issue.setReturnDate(returnedAt);
        issue.setIssueStatus(BookIssueStatus.RETURNED);
        copy.setCopyStatus(BookCopyStatus.AVAILABLE);
        return issueResponse(issue);
    }

    @Transactional
    public IssueResponse markFinePaid(Long issueId) {
        requireManager();
        BookIssue issue = issues.findByIdForUpdate(issueId)
                .orElseThrow(() -> new ResourceNotFoundException("Book issue was not found."));
        if (issue.getReturnDate() == null) throw new ConflictException("Fine can be collected after the book is returned.");
        if (issue.getFineAmount().signum() <= 0) throw new ConflictException("No fine is due for this issue.");
        if (issue.isFinePaid()) throw new ConflictException("Fine has already been recorded as paid.");
        issue.setFinePaid(true);
        return issueResponse(issue);
    }

    @Transactional(readOnly = true)
    public PagedResponse<IssueResponse> myIssues(Pageable pageable) {
        RoleName role = access.role();
        if (role != RoleName.STUDENT && role != RoleName.FACULTY) {
            throw new ForbiddenOperationException("Only students and faculty can view their own library history.");
        }
        return PagedResponse.from(issues.findAll(
                (root, query, cb) -> cb.equal(root.get("borrowerUser").get("id"), access.userId()), pageable
        ).map(this::issueResponse));
    }

    @Transactional(readOnly = true)
    public LibraryReport report() {
        requireManager();
        List<BookIssue> allIssues = issues.findAll();
        BigDecimal collected = allIssues.stream().filter(BookIssue::isFinePaid)
                .map(BookIssue::getFineAmount).reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal pending = allIssues.stream().filter(issue -> !issue.isFinePaid())
                .map(BookIssue::getFineAmount).reduce(BigDecimal.ZERO, BigDecimal::add);
        long overdue = allIssues.stream().filter(this::isOverdue).count();
        long totalCopies = copies.count();
        return new LibraryReport(
                books.count(),
                totalCopies,
                copies.countByCopyStatus(BookCopyStatus.AVAILABLE),
                copies.countByCopyStatus(BookCopyStatus.ISSUED),
                overdue,
                collected,
                pending
        );
    }

    private void requireEligibleBorrower(User borrower) {
        if (!borrower.isEnabled() || !borrower.isAccountNonLocked()) {
            throw new ConflictException("Borrower account is disabled or locked.");
        }
        RoleName role = borrower.getRole().getName();
        if (role == RoleName.STUDENT) {
            boolean eligible = students.findByUserId(borrower.getId())
                    .filter(student -> student.getAcademicStatus() == StudentStatus.ACTIVE).isPresent();
            if (!eligible) throw new ConflictException("Student is not eligible for library borrowing.");
            return;
        }
        if (role == RoleName.FACULTY) {
            boolean eligible = faculty.findByUserId(borrower.getId())
                    .filter(member -> member.getEmploymentStatus() == EmploymentStatus.ACTIVE).isPresent();
            if (!eligible) throw new ConflictException("Faculty member is not eligible for library borrowing.");
            return;
        }
        throw new ConflictException("Books can only be issued to active students or faculty.");
    }

    private Book requireBook(Long id) {
        return books.findById(id).orElseThrow(() -> new ResourceNotFoundException("Book was not found."));
    }

    private BookResponse bookResponse(Book book) {
        return new BookResponse(
                book.getId(), book.getIsbn(), book.getTitle(), book.getAuthor(), book.getPublisher(),
                book.getCategory(), book.getPublicationYear(), book.getEdition(), book.isActive(),
                copies.countByBookId(book.getId()),
                copies.countByBookIdAndCopyStatus(book.getId(), BookCopyStatus.AVAILABLE),
                copies.countByBookIdAndCopyStatus(book.getId(), BookCopyStatus.ISSUED)
        );
    }

    private CopyResponse copyResponse(BookCopy copy) {
        return new CopyResponse(copy.getId(), copy.getBook().getId(), copy.getAccessionNumber(),
                copy.getShelfLocation(), copy.getCopyStatus());
    }

    private IssueResponse issueResponse(BookIssue issue) {
        LocalDate today = LocalDate.now(clock);
        boolean overdue = issue.getReturnDate() == null && issue.getDueDate().isBefore(today);
        BookIssueStatus status = overdue ? BookIssueStatus.OVERDUE : issue.getIssueStatus();
        return new IssueResponse(
                issue.getId(), issue.getBookCopy().getId(), issue.getBookCopy().getAccessionNumber(),
                issue.getBookCopy().getBook().getIsbn(), issue.getBookCopy().getBook().getTitle(),
                issue.getBorrowerUser().getId(), issue.getBorrowerUser().getFullName(),
                issue.getBorrowerUser().getRole().getName(),
                issue.getIssuedByUser() == null ? null : issue.getIssuedByUser().getId(),
                issue.getIssueDate(), issue.getDueDate(), issue.getReturnDate(), status,
                issue.getFineAmount(), issue.isFinePaid(), overdue
        );
    }

    private boolean isOverdue(BookIssue issue) {
        return issue.getReturnDate() == null
                && issue.getDueDate().plusDays(graceDays).isBefore(LocalDate.now(clock));
    }

    private void applyBookRequest(Book book, BookRequest request) {
        book.setIsbn(request.isbn().trim());
        book.setTitle(request.title().trim());
        book.setAuthor(request.author().trim());
        book.setPublisher(trimToNull(request.publisher()));
        book.setCategory(request.category().trim());
        book.setPublicationYear(request.publicationYear());
        book.setEdition(trimToNull(request.edition()));
    }

    private boolean isManager() {
        RoleName role = access.role();
        return role == RoleName.SUPER_ADMIN || role == RoleName.COLLEGE_ADMIN || role == RoleName.LIBRARIAN;
    }

    private void requireManager() {
        access.require(RoleName.SUPER_ADMIN, RoleName.COLLEGE_ADMIN, RoleName.LIBRARIAN);
    }

    private void requireReader() {
        access.require(RoleName.SUPER_ADMIN, RoleName.COLLEGE_ADMIN, RoleName.LIBRARIAN,
                RoleName.STUDENT, RoleName.FACULTY);
    }

    private String trimToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
