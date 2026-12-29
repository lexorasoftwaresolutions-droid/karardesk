package com.karar.desk.service.impl;

import com.karar.desk.entity.CodeSequence;
import com.karar.desk.repository.CodeSequenceRepository;
import com.karar.desk.service.CodeSequenceService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CodeSequenceServiceImpl implements CodeSequenceService {

    private final CodeSequenceRepository codeSequenceRepository;

    public CodeSequenceServiceImpl(CodeSequenceRepository codeSequenceRepository) {
        this.codeSequenceRepository = codeSequenceRepository;
    }

    /** Joins the caller's transaction, so the row lock is held until the new record is committed. */
    @Override
    @Transactional
    public String nextCode(Long organizationId, String sequenceName, String prefix) {
        CodeSequence sequence = codeSequenceRepository.findForUpdate(organizationId, sequenceName)
                .orElseGet(() -> createSequence(organizationId, sequenceName));
        long issuedNumber = sequence.getNextValue();
        sequence.setNextValue(issuedNumber + 1);
        codeSequenceRepository.save(sequence);
        return String.format("%s-%04d", prefix, issuedNumber);
    }

    private CodeSequence createSequence(Long organizationId, String sequenceName) {
        CodeSequence sequence = new CodeSequence();
        sequence.setOrganizationId(organizationId);
        sequence.setSequenceName(sequenceName);
        sequence.setNextValue(1);
        return codeSequenceRepository.save(sequence);
    }
}
