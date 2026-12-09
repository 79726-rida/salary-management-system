package com.vistula.payroll.repository;

import com.vistula.payroll.model.Employee;
import com.vistula.payroll.model.Payslip;
import java.time.YearMonth;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PayslipRepository extends JpaRepository<Payslip, Long> {

    List<Payslip> findAllByOrderByPeriodDescGeneratedAtDesc();

    List<Payslip> findByPeriodOrderByEmployee_FullNameAsc(YearMonth period);

    List<Payslip> findByEmployeeOrderByPeriodDesc(Employee employee);

    Optional<Payslip> findByEmployeeAndPeriod(Employee employee, YearMonth period);

    boolean existsByEmployeeAndPeriod(Employee employee, YearMonth period);

    long countByEmployee(Employee employee);
}
