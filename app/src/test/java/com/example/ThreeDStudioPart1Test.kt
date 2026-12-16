package com.example

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToKey
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.core.ExportResolution
import com.example.data.local.NccProDatabase
import com.example.data.local.ProjectEntity
import com.example.data.model.AspectRatioPreset
import com.example.data.model.ProjectType
import com.example.data.repository.ProjectRepository
import com.example.threed.ThreeDAnimalSpecies
import com.example.threed.ThreeDBooleanMode
import com.example.threed.ThreeDCharacterArchetype
import com.example.threed.ThreeDCharacterConfig
import com.example.threed.ThreeDCharacterSubTool
import com.example.threed.ThreeDLayerSpec
import com.example.threed.ThreeDMeshModelingEngine
import com.example.threed.ThreeDMeshModifierSpec
import com.example.threed.ThreeDMeshOperation
import com.example.threed.ThreeDMeshPrimitive
import com.example.threed.ThreeDMirrorAxis
import com.example.threed.ThreeDModelPreset
import com.example.threed.ThreeDProjectTemplate
import com.example.threed.ThreeDRenderer
import com.example.threed.ThreeDRigControlMode
import com.example.threed.ThreeDRigSpec
import com.example.threed.ThreeDRiggingTool
import com.example.threed.ThreeDSculptMode
import com.example.threed.ThreeDSceneConfig
import com.example.threed.ThreeDStudioHomeDashboard
import com.example.threed.ThreeDStudioSection
import com.example.threed.ThreeDStudioWorkspaceScreen
import com.example.ui.theme.NccProTheme
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w411dp-h915dp-xxhdpi")
class ThreeDStudioPart1Test {

    @get:Rule
    val composeRule = createComposeRule()

    private lateinit var context: Context
    private lateinit var db: NccProDatabase
    private lateinit var repository: ProjectRepository

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        db = Room.inMemoryDatabaseBuilder(context, NccProDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repository = ProjectRepository(
            projectDao = db.projectDao(),
            exportRecordDao = db.exportRecordDao(),
            mediaClipDao = db.mediaClipDao(),
            timelineTrackItemDao = db.timelineTrackItemDao(),
        )
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun part1Models_coverAllSectionsPrimitivesOperationsCharacterAndRiggingTools() {
        assertEquals(11, ThreeDStudioSection.entries.size)
        assertEquals(6, ThreeDProjectTemplate.entries.size)
        assertEquals(7, ThreeDMeshPrimitive.entries.size)
        assertEquals(13, ThreeDMeshOperation.entries.size)
        assertEquals(3, ThreeDCharacterArchetype.entries.size)
        assertEquals(5, ThreeDAnimalSpecies.entries.size)
        assertEquals(10, ThreeDCharacterSubTool.entries.size)
        assertEquals(10, ThreeDRiggingTool.entries.size)
    }

    @Test
    fun meshModelingEngine_buildsPrimitivesAppliesAll13OperationsAndRoundTripsJson() {
        val coneTris = ThreeDMeshModelingEngine.buildPrimitiveTriangles(
            primitive = ThreeDMeshPrimitive.CONE,
            primary = 0xFFF59E0B.toInt(),
            accent = 0xFF00E5FF.toInt(),
        )
        val torusTris = ThreeDMeshModelingEngine.buildPrimitiveTriangles(
            primitive = ThreeDMeshPrimitive.TORUS,
            primary = 0xFFA855F7.toInt(),
            accent = 0xFFF5C542.toInt(),
        )
        assertTrue("Cone should have >= 24 triangles", coneTris.size >= 24)
        assertTrue("Torus should have >= 120 triangles", torusTris.size >= 120)

        val fullModifier = ThreeDMeshModifierSpec(
            primitiveOverride = ThreeDMeshPrimitive.TORUS,
            extrudeDepth = 0.45f,
            insetAmount = 0.16f,
            bevelWidth = 0.12f,
            loopCutCount = 2,
            knifeCutEnabled = true,
            knifeAngleDeg = 40f,
            mergeThreshold = 0.04f,
            subdivisionLevel = 1,
            smoothIterations = 1,
            sculptStrength = 0.28f,
            sculptMode = ThreeDSculptMode.TWIST,
            booleanMode = ThreeDBooleanMode.UNION,
            mirrorAxis = ThreeDMirrorAxis.X,
            arrayCount = 2,
            arraySpacingX = 1.4f,
            remeshDensity = 1,
            appliedOps = ThreeDMeshOperation.entries.map { it.id },
        )

        val modifiedTris = ThreeDMeshModelingEngine.applyMeshModifiers(
            baseTris = coneTris,
            mod = fullModifier,
            accentColor = 0xFFF5C542.toInt(),
        )
        assertTrue("Modified mesh must emit valid 3D triangles", modifiedTris.size > coneTris.size)

        val rigSpec = ThreeDRigSpec(
            hasSkeleton = true,
            showBonesOverlay = true,
            showWeightHeatmap = true,
            autoRigged = true,
            skinBound = true,
            controlMode = ThreeDRigControlMode.HYBRID,
            ikLeftHandY = 0.35f,
            facialJawOpen = 0.6f,
            facialSmile = 0.8f,
            bones = ThreeDRigSpec.createHumanoidSkeleton(),
        )
        assertEquals(12, rigSpec.bones.size)

        val animalCfg = ThreeDCharacterConfig(
            archetype = ThreeDCharacterArchetype.ANIMAL,
            animalSpecies = ThreeDAnimalSpecies.FOX,
        )
        val spec = ThreeDLayerSpec(
            layerId = "part1_roundtrip_1",
            label = "Rigged Fox Mesh",
            modelPreset = ThreeDModelPreset.CARTOON_CHARACTER,
            characterConfig = animalCfg,
            meshModifier = fullModifier,
            rigSpec = rigSpec,
        )
        val restored = ThreeDLayerSpec.fromJsonString(spec.toJsonString())
        assertNotNull(restored)
        assertEquals(ThreeDCharacterArchetype.ANIMAL, restored?.characterConfig?.archetype)
        assertEquals(ThreeDAnimalSpecies.FOX, restored?.characterConfig?.animalSpecies)
        assertEquals(ThreeDMeshPrimitive.TORUS, restored?.meshModifier?.primitiveOverride)
        assertEquals(ThreeDMirrorAxis.X, restored?.meshModifier?.mirrorAxis)
        assertEquals(ThreeDBooleanMode.UNION, restored?.meshModifier?.booleanMode)
        assertEquals(12, restored?.rigSpec?.bones?.size)
        assertTrue(restored?.rigSpec?.skinBound == true)
        assertTrue(restored?.rigSpec?.showWeightHeatmap == true)

        // Render rigged animal character + XYZ axis gizmo into a real Bitmap without crashing
        val bmp = Bitmap.createBitmap(320, 240, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        ThreeDRenderer.drawThreeDScene(
            canvas = canvas,
            width = 320f,
            height = 240f,
            layers = listOf(spec),
            sceneConfig = ThreeDSceneConfig(showBackdrop = true, showStageGrid = true),
            globalTimeMs = 1_200L,
            context = context,
        )
        bmp.recycle()
    }

    @Test
    fun homeDashboardUi_displaysHeroBannerQuickActionsStudioToolsAndBottomNav() {
        val sampleProject = ProjectEntity(
            id = 42L,
            title = "Cyber Fox Reel",
            projectType = ProjectType.VIDEO.id,
            aspectRatio = AspectRatioPreset.RATIO_9_16.id,
            targetFps = 60,
            targetResolution = ExportResolution.UHD_4K.shortLabel,
        )
        var clickedNew = false
        var openedProjectId = -1L

        composeRule.setContent {
            NccProTheme {
                ThreeDStudioHomeDashboard(
                    recentProjects = listOf(sampleProject),
                    allProjects = listOf(sampleProject),
                    onExitToNccPro = {},
                    onCreateNewProject = { _, _ -> clickedNew = true },
                    onOpenProject = { id, _ -> openedProjectId = id },
                    onImportThreeDModel = {},
                    onOpenAiStudioHub = {},
                )
            }
        }

        composeRule.onNodeWithTag("threed_home_dashboard").assertIsDisplayed()
        composeRule.onNodeWithText("3D Animation Studio").assertIsDisplayed()
        composeRule.onNodeWithText("Create · Animate · Export").assertIsDisplayed()
        composeRule.onNodeWithTag("threed_quick_new_project").assertIsDisplayed().performClick()
        assertTrue(clickedNew)

        composeRule.onNodeWithTag("threed_quick_my_projects").assertIsDisplayed()
        composeRule.onNodeWithTag("threed_quick_templates").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("threed_quick_import_3d").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("threed_home_bottom_nav").assertIsDisplayed()
        composeRule.onNodeWithTag("threed_home_dashboard_list").performScrollToKey(42L)
        composeRule.onNodeWithTag("threed_recent_project_42").assertIsDisplayed().performClick()
        assertEquals(42L, openedProjectId)
    }

    @Test
    fun workspaceUi_rendersTopBarLeftRail11SectionsAndPart1ToolPanels() {
        val projectId = runBlocking {
            repository.createProject(
                title = "Studio Test Scene",
                projectType = ProjectType.VIDEO,
                aspectRatio = AspectRatioPreset.RATIO_9_16,
                targetFps = 30,
                targetResolution = "1080p",
                workflowPreset = "3D Studio",
            )
        }

        composeRule.setContent {
            NccProTheme {
                var section by remember { mutableStateOf(ThreeDStudioSection.MODELING) }
                ThreeDStudioWorkspaceScreen(
                    projectId = projectId,
                    projectRepository = repository,
                    allProjects = emptyList(),
                    activeSection = section,
                    pendingTemplate = null,
                    pendingImportUri = null,
                    onConsumePendingTemplate = {},
                    onConsumePendingImport = {},
                    onSelectSection = { section = it },
                    onNavigateToDashboard = {},
                    onCreateNewProject = {},
                    onSwitchProject = {},
                    onOpenFullExport = {},
                    onOpenAiStudioHub = {},
                )
            }
        }

        composeRule.waitForIdle()
        composeRule.onNodeWithTag("threed_workspace_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("threed_workspace_top_bar").assertIsDisplayed()
        composeRule.onNodeWithTag("threed_workspace_left_rail").assertIsDisplayed()
        composeRule.onNodeWithTag("threed_interactive_viewport").assertIsDisplayed()
        composeRule.onNodeWithTag("threed_vp_toggle_persp_ortho").assertIsDisplayed()
        composeRule.onNodeWithTag("threed_vp_toggle_grid").assertIsDisplayed()
        composeRule.onNodeWithTag("threed_vp_toggle_bones").assertIsDisplayed()

        // Modeling panel is active initially -> verify primitives & ops
        composeRule.onNodeWithTag("threed_modeling_panel").assertExists()
        composeRule.onNodeWithTag("threed_primitive_torus").performScrollTo().performClick()

        // Switch to Character Studio via Left Rail
        composeRule.onNodeWithTag("threed_rail_character").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("threed_character_studio_panel").assertExists()

        // Switch to Rigging Studio via Left Rail
        composeRule.onNodeWithTag("threed_rail_rigging").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("threed_rigging_studio_panel").assertExists()
        composeRule.onNodeWithTag("threed_rig_add_skeleton_btn").performScrollTo().performClick()
    }
}
