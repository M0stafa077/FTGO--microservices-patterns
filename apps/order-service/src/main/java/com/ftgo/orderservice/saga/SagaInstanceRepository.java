package com.ftgo.orderservice.saga;

import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

interface SagaInstanceRepository extends JpaRepository<SagaInstance, UUID> {}
