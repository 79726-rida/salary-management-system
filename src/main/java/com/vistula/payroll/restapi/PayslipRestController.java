package com.vistula.payroll.restapi;

import com.vistula.payroll.model.Payslip;
import com.vistula.payroll.restapi.dto.PayslipDto;
import com.vistula.payroll.restapi.dto.PayslipGenerateRequest;
import com.vistula.payroll.service.PayslipService;
import jakarta.validation.Valid;
import java.net.URI;
import java.time.YearMonth;
import java.util.List;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/payslips")
public class PayslipRestController {

    private final PayslipService payslipService;

    public PayslipRestController(PayslipService payslipService) {
        this.payslipService = payslipService;
    }

    @GetMapping
    public List<PayslipDto> list(@RequestParam(required = false) YearMonth period) {
        // YearMonth is converted by Spring's formatting service; "2026-13" -> 400 Bad Request
        List<Payslip> payslips = period == null
                ? payslipService.findAll()
                : payslipService.findByPeriod(period);
        return payslips.stream().map(PayslipDto::from).toList();
    }

    @GetMapping("/{id}")
    public PayslipDto get(@PathVariable Long id) {
        return PayslipDto.from(payslipService.findById(id));
    }

    @PostMapping
    public ResponseEntity<PayslipDto> generate(@Valid @RequestBody PayslipGenerateRequest request) {
        Payslip payslip = payslipService.generate(
                request.employeeId(), request.period(), request.allowanceOrZero(), request.bonusOrZero());
        return ResponseEntity.created(URI.create("/api/payslips/" + payslip.getId())).body(PayslipDto.from(payslip));
    }
}
