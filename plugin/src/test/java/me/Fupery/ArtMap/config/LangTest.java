package me.Fupery.ArtMap.config;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.io.FileNotFoundException;
import java.io.IOException;
import java.lang.reflect.Method;

import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.ChatColor;
import org.junit.Assert;
import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.ExpectedException;

import me.Fupery.ArtMap.ArtMap;
import me.Fupery.ArtMap.Compatibility.CompatibilityManager;
import me.Fupery.ArtMap.api.Config.Configuration;
import me.Fupery.ArtMap.api.Config.Lang;
import me.Fupery.ArtMap.mocks.MockUtil;

public class LangTest {

    private MockUtil mocks;

    @Rule
    public ExpectedException exceptionRule = ExpectedException.none();

    @Before
    public void setup() throws Exception {
        mocks = new MockUtil();
        mocks.mockArtMap();
    }

    @Test
    public void testLangInit() throws NoSuchFieldException, SecurityException, FileNotFoundException, IOException,
            InvalidConfigurationException {
        ArtMap mockPlugin = this.mocks.getArtmapMock();
        CompatibilityManager mockCompatibilityManager = mock(CompatibilityManager.class);
        when(ArtMap.instance().getCompatManager()).thenReturn(mockCompatibilityManager);
        Configuration config = new Configuration(mockPlugin);
        Lang.load(mockPlugin, config);
        String[] needCanvas = Lang.ActionBar.NEED_CANVAS.get();
        Assert.assertFalse("NEED_CANVAS should not have returned empty!", needCanvas.length==0);
        Assert.assertEquals("Place a canvas on the easel to paint. /art for more info.", ChatColor.stripColor(needCanvas[0]));
    }

    @Test
    public void testLegacyFormattedPlaceholderSplitByGradient() throws Exception {
        Method formatter = Lang.class.getDeclaredMethod("formatLegacyPlaceholders", String.class, Object[].class);
        formatter.setAccessible(true);

        String splitPlaceholder = "%" + ChatColor.COLOR_CHAR + "x"
                + ChatColor.COLOR_CHAR + "8"
                + ChatColor.COLOR_CHAR + "f"
                + ChatColor.COLOR_CHAR + "c"
                + ChatColor.COLOR_CHAR + "7"
                + ChatColor.COLOR_CHAR + "f"
                + ChatColor.COLOR_CHAR + "f"
                + "s";

        String formatted = (String) formatter.invoke(null, "Saved '" + splitPlaceholder + "'.", new Object[] { "Sun%Rise" });
        Assert.assertEquals("Saved 'Sun%Rise'.", formatted);
    }
}
