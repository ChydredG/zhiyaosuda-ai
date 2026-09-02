package com.medicine.service.impl;

import com.medicine.common.exception.BusinessException;
import com.medicine.mapper.DrugImageMapper;
import com.medicine.pojo.entity.DrugImage;
import com.medicine.pojo.entity.DrugSpu;
import com.medicine.service.DrugSkuService;
import com.medicine.service.DrugSpuService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.util.ReflectionTestUtils;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class DrugImageServiceImplTest {

    @Mock
    private DrugImageMapper mapper;
    @Mock
    private DrugSpuService drugSpuService;
    @Mock
    private DrugSkuService drugSkuService;

    private DrugImageServiceImpl service;

    @BeforeEach
    void setUp() {
        service = new DrugImageServiceImpl(drugSpuService, drugSkuService);
        ReflectionTestUtils.setField(service, "baseMapper", mapper);
    }

    @Test
    void shouldStoreValidatedImageBytes() {
        byte[] bytes = new byte[]{1, 2, 3, 4};
        MockMultipartFile file = new MockMultipartFile("file", "box.png", "image/png", bytes);
        when(drugSpuService.getById(1L)).thenReturn(DrugSpu.builder().id(1L).build());
        when(mapper.insert(any(DrugImage.class))).thenAnswer(invocation -> {
            DrugImage image = invocation.getArgument(0);
            image.setId(8L);
            return 1;
        });
        when(mapper.selectById(8L)).thenAnswer(invocation -> DrugImage.builder()
                .id(8L).spuId(1L).imageData(bytes).contentType("image/png")
                .originalName("box.png").fileSize(4L).imageType("MAIN").sort(0).build());

        DrugImage result = service.createImage(1L, null, "MAIN", 0, file);

        assertEquals(8L, result.getId());
        assertArrayEquals(bytes, result.getImageData());
    }

    @Test
    void shouldRejectUnsupportedImage() {
        MockMultipartFile file = new MockMultipartFile("file", "box.gif", "image/gif", new byte[]{1});
        when(drugSpuService.getById(1L)).thenReturn(DrugSpu.builder().id(1L).build());

        BusinessException exception = assertThrows(BusinessException.class,
                () -> service.createImage(1L, null, "MAIN", 0, file));

        assertEquals("UNSUPPORTED_IMAGE", exception.getCode());
    }
}
