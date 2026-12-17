package com.smartcampus.backend.library.repository;

import com.smartcampus.backend.library.entity.BookCopy;
import com.smartcampus.backend.library.entity.BookCopyStatus;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface BookCopyRepository extends JpaRepository<BookCopy, Long> {
    Optional<BookCopy> findByAccessionNumberIgnoreCase(String accessionNumber);
    List<BookCopy> findByBookIdAndCopyStatus(Long bookId, BookCopyStatus copyStatus);
    List<BookCopy> findByBookId(Long bookId);
    long countByBookId(Long bookId);
    long countByBookIdAndCopyStatus(Long bookId, BookCopyStatus copyStatus);
    long countByCopyStatus(BookCopyStatus copyStatus);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select c from BookCopy c where c.id = :id")
    Optional<BookCopy> findByIdForUpdate(@Param("id") Long id);
}
