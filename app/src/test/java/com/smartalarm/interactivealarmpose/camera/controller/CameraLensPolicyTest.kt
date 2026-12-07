package com.smartalarm.interactivealarmpose.camera.controller

import com.smartalarm.interactivealarmpose.camera.model.CameraLens
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class CameraLensPolicyTest {
    @Test fun `rear camera is the default when available`() = assertEquals(CameraLens.Back, CameraLensPolicy.initial(true, true))
    @Test fun `front camera is fallback when rear is unavailable`() = assertEquals(CameraLens.Front, CameraLensPolicy.initial(false, true))
    @Test fun `no camera returns null`() = assertNull(CameraLensPolicy.initial(false, false))
    @Test fun `switch changes lens when both cameras exist`() = assertEquals(CameraLens.Front, CameraLensPolicy.switch(CameraLens.Back, true, true))
    @Test fun `switch keeps lens when alternate camera is unavailable`() = assertEquals(CameraLens.Back, CameraLensPolicy.switch(CameraLens.Back, true, false))
}
