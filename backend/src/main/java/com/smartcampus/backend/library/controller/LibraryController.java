package com.smartcampus.backend.library.controller;

import com.smartcampus.backend.common.dto.PagedResponse;
import com.smartcampus.backend.library.dto.LibraryDtos.*;
import com.smartcampus.backend.library.entity.BookIssueStatus;
import com.smartcampus.backend.library.service.LibraryService;
import jakarta.validation.Valid;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/library")
public class LibraryController {

    private final LibraryService library;

    public LibraryController(LibraryService library) {
        this.library = library;
    }

    @GetMapping("/books")
    public PagedResponse<BookResponse> books(
            @RequestParam(required = false) String search,
            @RequestParam(required = false) String category,
            @RequestParam(defaultValue = "false") boolean availableOnly,
            @PageableDefault(size = 20, sort = "title") Pageable pageable
    ) {
        return library.searchBooks(search, category, availableOnly, pageable);
    }

    @GetMapping("/search")
    public PagedResponse<BookResponse> search(
            @RequestParam(required = false) String search,
            @RequestParam(required = false) String category,
            @RequestParam(defaultValue = "false") boolean availableOnly,
            @PageableDefault(size = 20, sort = "title") Pageable pageable
    ) {
        return library.searchBooks(search, category, availableOnly, pageable);
    }

    @GetMapping("/books/{id}")
    public BookResponse book(@PathVariable Long id) {
        return library.getBook(id);
    }

    @PostMapping("/books")
    @ResponseStatus(HttpStatus.CREATED)
    public BookResponse createBook(@Valid @RequestBody BookRequest request) {
        return library.createBook(request);
    }

    @PutMapping("/books/{id}")
    public BookResponse updateBook(@PathVariable Long id, @Valid @RequestBody BookRequest request) {
        return library.updateBook(id, request);
    }

    @PatchMapping("/books/{id}/active")
    public BookResponse setBookActive(@PathVariable Long id, @RequestParam boolean active) {
        return library.setBookActive(id, active);
    }

    @GetMapping("/books/{id}/copies")
    public List<CopyResponse> copies(@PathVariable Long id) {
        return library.listCopies(id);
    }

    @GetMapping("/borrowers")
    public List<BorrowerResponse> borrowers(@RequestParam(required = false) String search) {
        return library.borrowers(search);
    }

    @PostMapping("/books/{id}/copies")
    @ResponseStatus(HttpStatus.CREATED)
    public CopyResponse addCopy(@PathVariable Long id, @Valid @RequestBody CopyRequest request) {
        return library.addCopy(id, request);
    }

    @PatchMapping("/books/{id}/copies/{copyId}")
    public CopyResponse updateCopy(
            @PathVariable Long id,
            @PathVariable Long copyId,
            @Valid @RequestBody CopyStatusRequest request
    ) {
        return library.updateCopyStatus(id, copyId, request);
    }

    @GetMapping("/issues")
    public PagedResponse<IssueResponse> issues(
            @RequestParam(required = false) BookIssueStatus status,
            @RequestParam(required = false) Long borrowerUserId,
            @PageableDefault(size = 20, sort = "dueDate") Pageable pageable
    ) {
        return library.listIssues(status, borrowerUserId, pageable);
    }

    @PostMapping("/issues")
    @ResponseStatus(HttpStatus.CREATED)
    public IssueResponse issue(@Valid @RequestBody IssueRequest request) {
        return library.issueBook(request);
    }

    @PostMapping("/issues/{id}/return")
    public IssueResponse returnBook(@PathVariable Long id) {
        return library.returnBook(id);
    }

    @PostMapping("/issues/{id}/fine-payment")
    public IssueResponse markFinePaid(@PathVariable Long id) {
        return library.markFinePaid(id);
    }

    @GetMapping("/my-issues")
    public PagedResponse<IssueResponse> myIssues(@PageableDefault(size = 20, sort = "dueDate") Pageable pageable) {
        return library.myIssues(pageable);
    }

    @GetMapping("/reports")
    public LibraryReport report() {
        return library.report();
    }
}
