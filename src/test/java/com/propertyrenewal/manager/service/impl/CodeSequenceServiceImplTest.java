package com.propertyrenewal.manager.service.impl;

import com.propertyrenewal.manager.entity.CodeSequence;
import com.propertyrenewal.manager.repository.CodeSequenceRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CodeSequenceServiceImplTest {

    @Mock
    private CodeSequenceRepository codeSequenceRepository;
    @InjectMocks
    private CodeSequenceServiceImpl service;

    @Test
    void existingSequenceHandsOutTheNextNumberAndAdvances() {
        CodeSequence sequence = new CodeSequence();
        sequence.setNextValue(5);
        when(codeSequenceRepository.findForUpdate(7L, "CLIENT")).thenReturn(Optional.of(sequence));

        String code = service.nextCode(7L, "CLIENT", "CL");

        assertThat(code).isEqualTo("CL-0005");
        assertThat(sequence.getNextValue()).isEqualTo(6);
        verify(codeSequenceRepository).save(sequence);
    }

    @Test
    void missingSequenceIsCreatedAndStartsAtOne() {
        when(codeSequenceRepository.findForUpdate(7L, "AGREEMENT")).thenReturn(Optional.empty());
        when(codeSequenceRepository.save(any(CodeSequence.class))).thenAnswer(call -> call.getArgument(0));

        String code = service.nextCode(7L, "AGREEMENT", "AG");

        assertThat(code).isEqualTo("AG-0001");
        ArgumentCaptor<CodeSequence> captor = ArgumentCaptor.forClass(CodeSequence.class);
        verify(codeSequenceRepository, atLeastOnce()).save(captor.capture());
        assertThat(captor.getValue().getOrganizationId()).isEqualTo(7L);
        assertThat(captor.getValue().getSequenceName()).isEqualTo("AGREEMENT");
        assertThat(captor.getValue().getNextValue()).isEqualTo(2);
    }
}
