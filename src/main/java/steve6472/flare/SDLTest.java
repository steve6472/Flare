package steve6472.flare;

import org.lwjgl.PointerBuffer;
import org.lwjgl.sdl.SDL_Event;
import org.lwjgl.sdl.SDL_KeyboardEvent;
import org.lwjgl.sdl.SDL_WindowEvent;
import org.lwjgl.system.Callback;
import org.lwjgl.system.MemoryStack;

import static org.lwjgl.sdl.SDLError.SDL_GetError;
import static org.lwjgl.sdl.SDLEvents.*;
import static org.lwjgl.sdl.SDLInit.*;
import static org.lwjgl.sdl.SDLKeycode.*;
import static org.lwjgl.sdl.SDLMouse.SDL_GetWindowRelativeMouseMode;
import static org.lwjgl.sdl.SDLMouse.SDL_SetWindowRelativeMouseMode;
import static org.lwjgl.sdl.SDLProperties.*;
import static org.lwjgl.sdl.SDLVideo.*;
import static org.lwjgl.system.MemoryUtil.NULL;

/**
 * Created by steve6472
 * Date: 9/5/2026
 * Project: Flare <br>
 *
 */
public class SDLTest
{
    static boolean continueRunning = true;
    static long window;

    static void main()
    {
        checkSdlError(SDL_SetAppMetadata("Flare", "1.1", "steve6472.flare.core.Flare"));
        checkSdlError(SDL_SetAppMetadataProperty(SDL_PROP_APP_METADATA_CREATOR_STRING, "steve6472"));
        checkSdlError(SDL_SetAppMetadataProperty(SDL_PROP_APP_METADATA_TYPE_STRING, "game"));
        //        checkSdlError(SDL_SetAppMetadataProperty(SDL_PROP_APP_METADATA_URL_STRING, "https://www.lwjgl.org/"));
        //        checkSdlError(SDL_SetAppMetadataProperty(SDL_PROP_APP_METADATA_COPYRIGHT_STRING, "License terms: https://www.lwjgl.org/license"));

        if (!SDL_Init(SDL_INIT_VIDEO)) {
            throw new IllegalStateException("Unable to initialize SDL: " + SDL_GetError());
        }

        int WIDTH = 16 * 40;
        int HEIGHT = 9 * 40;

        int props = SDL_CreateProperties();

        checkSdlError(SDL_SetNumberProperty(props, SDL_PROP_WINDOW_CREATE_X_NUMBER, SDL_WINDOWPOS_CENTERED));
        checkSdlError(SDL_SetNumberProperty(props, SDL_PROP_WINDOW_CREATE_Y_NUMBER, SDL_WINDOWPOS_CENTERED));
        checkSdlError(SDL_SetNumberProperty(props, SDL_PROP_WINDOW_CREATE_WIDTH_NUMBER, WIDTH));
        checkSdlError(SDL_SetNumberProperty(props, SDL_PROP_WINDOW_CREATE_HEIGHT_NUMBER, HEIGHT));
        checkSdlError(SDL_SetBooleanProperty(props, SDL_PROP_WINDOW_CREATE_VULKAN_BOOLEAN, true));
        checkSdlError(SDL_SetStringProperty(props, SDL_PROP_WINDOW_CREATE_TITLE_STRING, "SDL Gears Demo"));
        checkSdlError(SDL_SetBooleanProperty(props, SDL_PROP_WINDOW_CREATE_RESIZABLE_BOOLEAN, true));

        window = SDL_CreateWindowWithProperties(props);
        SDL_DestroyProperties(props);

        SDL_SetWindowMinimumSize(window, WIDTH, HEIGHT);

        try (MemoryStack stack = MemoryStack.stackPush()) {
            SDL_Event event = SDL_Event.calloc(stack);
            while (continueRunning) {
                while (SDL_PollEvent(event)) {
                    handleEvent(event);
                }


            }
        }

        destroy();
        SDL_Quit();
    }

    private static void handleEvent(SDL_Event event) {
        switch (event.type()) {
            case SDL_EVENT_QUIT:
                continueRunning = false;
                break;
            case SDL_EVENT_WINDOW_PIXEL_SIZE_CHANGED:
            case SDL_EVENT_WINDOW_METAL_VIEW_RESIZED:
                // USE_SDL_MAIN_CALLBACKS only
                SDL_WindowEvent we = event.window();
//                framebufferSizeChanged(window, we.data1(), we.data2());
                break;
            case SDL_EVENT_KEY_DOWN:
                SDL_KeyboardEvent keyEvent = event.key();
                switch (keyEvent.key()) {
                    case SDLK_ESCAPE:
                        continueRunning = false;
                        break;
                    case SDLK_A:
                        SDL_FlashWindow(window, SDL_FLASH_BRIEFLY);
                        break;
//                    case SDLK_F:
//                        try (MemoryStack s = MemoryStack.stackPush()) {
//                            IntBuffer a = s.ints(0);
//                            IntBuffer b = s.ints(0);
//
//                            SDL_GetWindowPosition(window, a, b);
//                            xpos = a.get(0);
//                            ypos = b.get(0);
//
//                            SDL_GetWindowSize(window, a, b);
//                            width = a.get(0);
//                            height = b.get(0);
//                        }
//                        SDL_SetWindowFullscreen(window, true);
//                        break;
                    case SDLK_G:
                        SDL_SetWindowRelativeMouseMode(window, !SDL_GetWindowRelativeMouseMode(window));
                        break;
                    case SDLK_O:
                        float prevOpacity = SDL_GetWindowOpacity(window);
                        SDL_SetWindowOpacity(window, prevOpacity > 0.75f ? 0.5f : 1.0f);
                        break;
                    case SDLK_R:
                        SDL_SetWindowResizable(window, (SDL_GetWindowFlags(window) & SDL_WINDOW_RESIZABLE) == 0);
                        break;
                    case SDLK_U:
                        SDL_SetWindowBordered(window, (SDL_GetWindowFlags(window) & SDL_WINDOW_BORDERLESS) != 0);
                        break;
//                    case SDLK_W:
//                        SDL_SetWindowFullscreen(window, false);
//                        SDL_SetWindowPosition(window, xpos, ypos);
//                        SDL_SetWindowSize(window, width, height);
//                        break;
                }
                break;
            default:
                break;
        }
    }

    private static void destroy() {

        if (window != NULL) {
            SDL_DestroyWindow(window);
            window = NULL;
        }

        try (MemoryStack stack = MemoryStack.stackPush()) {
            PointerBuffer pp = stack.mallocPointer(1);
            if (SDL_GetEventFilter(pp, null)) {
                Callback.free(pp.get(0));
            }
        }

        if (SDL_WasInit(SDL_INIT_VIDEO) != 0) {
            SDL_QuitSubSystem(SDL_INIT_VIDEO);
        }
    }

    private static void checkSdlError(boolean success) {
        if (!success) {
            throw new IllegalStateException("SDL error encountered: " + SDL_GetError());
        }
    }

    private static long checkSdlError(long resultPointer) {
        if (resultPointer == 0) {
            throw new IllegalStateException("SDL error encountered: " + SDL_GetError());
        }
        return resultPointer;
    }
}
