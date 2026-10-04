package com.mindbridge.wishmap.context.party.domain

import jakarta.persistence.LockModeType
import org.springframework.data.domain.Pageable
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Lock
import org.springframework.data.jpa.repository.Query
import org.springframework.data.repository.query.Param
import java.time.LocalDateTime

interface PartyRepository : JpaRepository<Party, Long> {
    @Query("""
        select p from Party p
        where p.status = 'OPEN' and p.startsAt > :now and p.startsAt < :startsBefore
          and (:category = '' or p.category = :category)
          and (:query = '' or lower(p.title) like concat('%', :query, '%')
               or lower(p.venueName) like concat('%', :query, '%')
               or lower(p.venueAddress) like concat('%', :query, '%'))
          and (:availableOnly = false or
               (select count(m) from PartyMember m where m.party = p and m.status = 'APPROVED') < p.capacity - 1)
        order by p.startsAt asc, p.id asc
    """)
    fun findUpcoming(
        @Param("now") now: LocalDateTime,
        @Param("query") query: String,
        @Param("category") category: String,
        @Param("startsBefore") startsBefore: LocalDateTime,
        @Param("availableOnly") availableOnly: Boolean,
        pageable: Pageable
    ): List<Party>

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select p from Party p where p.id = :id")
    fun lockById(@Param("id") id: Long): Party?
}

interface PartyMemberRepository : JpaRepository<PartyMember, Long> {
    fun findByPartyIdAndUserId(partyId: Long, userId: Long): PartyMember?
    fun findByPartyIdOrderByCreatedAtAsc(partyId: Long): List<PartyMember>
    fun countByPartyIdAndStatus(partyId: Long, status: String): Long
}
