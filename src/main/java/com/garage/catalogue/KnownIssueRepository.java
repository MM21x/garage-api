package com.garage.catalogue;

import java.util.Collection;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

public interface KnownIssueRepository extends JpaRepository<KnownIssue, Long> {

    List<KnownIssue> findByProfileKey(String profileKey);

    List<KnownIssue> findByProfileKeyIn(Collection<String> profileKeys);
}
