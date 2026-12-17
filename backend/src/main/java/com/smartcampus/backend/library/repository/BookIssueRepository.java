package com.smartcampus.backend.library.repository;

import com.smartcampus.backend.library.entity.BookIssue;
import com.smartcampus.backend.library.entity.BookIssueStatus;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface BookIssueRepository extends JpaRepository<BookIssue, Long>, JpaSpecificationExecutor<BookIssue> {
    List<BookIssue> findByBorrowerUserId(Long borrowerUserId);
    List<BookIssue> findByIssueStatus(BookIssueStatus issueStatus);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select i from BookIssue i where i.id = :id")
    java.util.Optional<BookIssue> findByIdForUpdate(@Param("id") Long id);
}
