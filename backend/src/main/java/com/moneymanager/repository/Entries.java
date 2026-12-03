package com.moneymanager.repository;
import com.moneymanager.entity.Entry;
import org.springframework.data.jpa.repository.*;
import java.util.*;

public interface Entries extends JpaRepository<Entry, Long>, JpaSpecificationExecutor<Entry> {
    Optional<Entry> findByIdAndOwnerId(long id, long ownerId);
    @Query("select e.kind as kind, sum(e.amount) as total from Entry e where e.ownerId = :owner group by e.kind")
    List<KindTotal> sums(long owner);
    interface KindTotal {
        com.moneymanager.entity.Kind getKind();
        java.math.BigDecimal getTotal();
    }
    @Query("""
        select year(e.bookedOn) as bookedYear, month(e.bookedOn) as bookedMonth,
               e.kind as kind, sum(e.amount) as total
          from Entry e
         where e.ownerId = :owner and e.bookedOn between :start and :end
         group by year(e.bookedOn), month(e.bookedOn), e.kind
        """)
    List<MonthlyTotal> monthly(long owner, java.time.LocalDate start, java.time.LocalDate end);

    interface MonthlyTotal extends KindTotal {
        Integer getBookedYear();
        Integer getBookedMonth();
    }

    @Query("""
        select e.category.name as name, sum(e.amount) as total
          from Entry e
         where e.ownerId = :owner and e.kind = :kind and e.bookedOn between :start and :end
         group by e.category.name
         order by sum(e.amount) desc, e.category.name
        """)
    List<CategoryTotal> breakdown(long owner, com.moneymanager.entity.Kind kind, java.time.LocalDate start, java.time.LocalDate end);

    interface CategoryTotal {
        String getName();
        java.math.BigDecimal getTotal();
    }

    boolean existsByCategoryIdAndOwnerId(long categoryId, long ownerId);
}
