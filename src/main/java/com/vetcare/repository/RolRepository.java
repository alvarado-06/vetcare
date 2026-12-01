package com.vetcare.repository;

import com.vetcare.entity.Rol;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface RolRepository extends JpaRepository<Rol, Integer> {

    List<Rol> findAllByOrderById();
}
