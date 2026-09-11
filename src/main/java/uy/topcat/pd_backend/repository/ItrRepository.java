package uy.topcat.pd_backend.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import uy.topcat.pd_backend.model.Itr;

@Repository
public interface ItrRepository extends JpaRepository<Itr, Long> {
}
