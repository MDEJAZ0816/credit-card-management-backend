package com.application.ejaz.creditcard.cardservice.repository;

import com.application.ejaz.creditcard.cardservice.entity.CardLifecycleEvent;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CardLifecycleEventRepository extends JpaRepository<CardLifecycleEvent, String> { }
