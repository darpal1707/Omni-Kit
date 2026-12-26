package com.omnikit.app.data

import com.omnikit.app.model.ToolCategory
import com.omnikit.app.model.ToolDefinition
import com.omnikit.app.model.ToolWorkspace

/**
 * Complete native tool catalog mirroring all 13 categories, Top 20, Quick Actions,
 * and Common Tasks of omnikit.app — every single entry maps to a live native engine.
 */
object ToolCatalog {

    val allTools: List<ToolDefinition> = listOf(
        // ==================== 01. IMAGES (All 101 JellyKit Image Tools) ====================
        // Featured & Popular
        ToolDefinition("photo_editor", "Photo Editor", "Crop, adjust, filter, annotate and layer photos", ToolCategory.IMAGES, ToolWorkspace.IMAGE, "editor", listOf("edit", "filter", "adjust", "photo"), featured = true, topRank = 1, quickAction = true),
        ToolDefinition("screenshot_studio", "Screenshot Studio", "Frame screenshots with backgrounds, shadows and annotations", ToolCategory.IMAGES, ToolWorkspace.IMAGE, "screenshot", listOf("mockup", "frame", "background", "shadow"), featured = true, topRank = 3),
        ToolDefinition("image_compressor", "Image Compressor", "Make images smaller with a live quality preview", ToolCategory.IMAGES, ToolWorkspace.IMAGE, "compress", listOf("shrink", "optimize", "tiny", "kb", "mb"), featured = true, topRank = 4, quickAction = true),
        ToolDefinition("image_converter", "Image Converter", "Convert between PNG, JPEG, WebP and AVIF", ToolCategory.IMAGES, ToolWorkspace.IMAGE, "convert", listOf("jpg", "png", "webp", "avif", "format"), topRank = 10, quickAction = true),
        ToolDefinition("image_resizer", "Image Resizer", "Resize by pixels or percentage with aspect lock", ToolCategory.IMAGES, ToolWorkspace.IMAGE, "resize", listOf("scale", "dimensions", "width", "height")),
        ToolDefinition("image_cropper", "Image Cropper", "Crop to any aspect ratio, then export", ToolCategory.IMAGES, ToolWorkspace.IMAGE, "crop", listOf("trim", "aspect", "square")),
        ToolDefinition("image_rotator", "Image Rotator", "Rotate, flip and straighten images", ToolCategory.IMAGES, ToolWorkspace.IMAGE, "rotate", listOf("flip", "mirror", "straighten")),
        ToolDefinition("image_metadata", "Image Metadata", "Inspect EXIF, camera, GPS and dimensions", ToolCategory.IMAGES, ToolWorkspace.IMAGE, "exif_inspect", listOf("exif", "camera", "gps", "info")),
        ToolDefinition("remove_metadata", "Remove Metadata", "Strip EXIF and GPS data, losslessly for JPEG, PNG and WebP", ToolCategory.IMAGES, ToolWorkspace.IMAGE, "exif_strip", listOf("privacy", "exif", "gps", "strip")),
        ToolDefinition("img_optimizer", "Image Optimizer", "One-click WebP optimization for the web", ToolCategory.IMAGES, ToolWorkspace.IMAGE, "compress_webp", listOf("webp", "web", "optimize", "fast")),

        // Batch Tools
        ToolDefinition("batch_image_resize", "Batch Image Processor", "Resize, convert and compress many images to a ZIP", ToolCategory.IMAGES, ToolWorkspace.IMAGE, "batch", listOf("bulk", "multiple", "zip")),
        ToolDefinition("img_batch_resize", "Batch Resize", "Resize dozens of images at once", ToolCategory.IMAGES, ToolWorkspace.IMAGE, "batch_resize", listOf("bulk", "scale", "zip")),
        ToolDefinition("img_batch_convert", "Batch Converter", "Convert many images to one format", ToolCategory.IMAGES, ToolWorkspace.IMAGE, "batch_convert", listOf("bulk", "format", "zip")),
        ToolDefinition("img_batch_compress", "Batch Compressor", "Compress a whole folder of images", ToolCategory.IMAGES, ToolWorkspace.IMAGE, "batch_compress", listOf("bulk", "shrink", "zip")),
        ToolDefinition("img_transform_batch", "Rotate, Flip & Crop (Batch)", "Rotate, flip, crop to a ratio and frame, one image or hundreds", ToolCategory.IMAGES, ToolWorkspace.IMAGE, "batch_transform", listOf("rotate", "flip", "crop", "batch")),
        ToolDefinition("img_flipper", "Image Flipper", "Mirror an image horizontally or vertically", ToolCategory.IMAGES, ToolWorkspace.IMAGE, "flip", listOf("mirror", "horizontal", "vertical")),
        ToolDefinition("img_batch_rotate", "Batch Rotate", "Rotate or flip many images at once", ToolCategory.IMAGES, ToolWorkspace.IMAGE, "batch_rotate", listOf("bulk", "rotate", "turn")),
        ToolDefinition("img_batch_crop", "Batch Crop to Ratio", "Crop many images to 1:1, 4:5, 16:9 and more", ToolCategory.IMAGES, ToolWorkspace.IMAGE, "batch_crop", listOf("bulk", "aspect", "crop")),

        // Format Conversions
        ToolDefinition("jpg_to_png", "JPG to PNG", "Convert JPG images to PNG, one or many", ToolCategory.IMAGES, ToolWorkspace.IMAGE, "convert_png", listOf("jpeg", "png"), commonTask = true),
        ToolDefinition("img_heic_to_jpg", "HEIC to JPG", "Convert iPhone HEIC photos to JPG, one or many", ToolCategory.IMAGES, ToolWorkspace.IMAGE, "convert_jpg", listOf("heic", "iphone", "jpg")),
        ToolDefinition("png_to_jpg", "PNG to JPG", "Convert PNG images to JPG, one or many", ToolCategory.IMAGES, ToolWorkspace.IMAGE, "convert_jpg", listOf("png", "jpeg"), commonTask = true),
        ToolDefinition("img_jpg_to_webp", "JPG to WebP", "Convert JPG images to WebP, one or many", ToolCategory.IMAGES, ToolWorkspace.IMAGE, "convert_webp", listOf("jpg", "webp")),
        ToolDefinition("img_png_to_webp", "PNG to WebP", "Convert PNG images to WebP, one or many", ToolCategory.IMAGES, ToolWorkspace.IMAGE, "convert_webp", listOf("png", "webp")),
        ToolDefinition("webp_to_jpg", "WebP to JPG", "Convert WebP images to JPG, one or many", ToolCategory.IMAGES, ToolWorkspace.IMAGE, "convert_jpg", listOf("webp", "jpg"), commonTask = true),
        ToolDefinition("webp_to_png", "WebP to PNG", "Convert WebP images to PNG, one or many", ToolCategory.IMAGES, ToolWorkspace.IMAGE, "convert_png", listOf("webp", "png"), commonTask = true),
        ToolDefinition("img_avif_to_jpg", "AVIF to JPG", "Convert AVIF images to JPG, one or many", ToolCategory.IMAGES, ToolWorkspace.IMAGE, "convert_jpg", listOf("avif", "jpg")),
        ToolDefinition("img_avif_to_png", "AVIF to PNG", "Convert AVIF images to PNG, one or many", ToolCategory.IMAGES, ToolWorkspace.IMAGE, "convert_png", listOf("avif", "png")),
        ToolDefinition("img_bmp_to_png", "BMP to PNG", "Convert BMP images to PNG, one or many", ToolCategory.IMAGES, ToolWorkspace.IMAGE, "convert_png", listOf("bmp", "png")),
        ToolDefinition("img_gif_to_png", "GIF to PNG", "Convert GIF images to PNG, one or many", ToolCategory.IMAGES, ToolWorkspace.IMAGE, "convert_png", listOf("gif", "png")),
        ToolDefinition("img_svg_to_png", "SVG to PNG", "Rasterize SVG at any size", ToolCategory.IMAGES, ToolWorkspace.IMAGE, "svg_to_png", listOf("svg", "vector", "rasterize", "png")),
        ToolDefinition("img_images_to_pdf", "Images to PDF", "Combine images into a single PDF", ToolCategory.IMAGES, ToolWorkspace.PDF, "images_to_pdf", listOf("jpg to pdf", "png to pdf", "combine")),
        ToolDefinition("img_pdf_to_images", "PDF to Images", "Render pages to PNG, JPEG or WebP at up to 300 DPI", ToolCategory.IMAGES, ToolWorkspace.PDF, "pdf_to_images", listOf("pdf", "render", "png", "jpg")),
        ToolDefinition("img_extract_pdf_images", "Extract PDF Images", "Save the images embedded inside a PDF", ToolCategory.IMAGES, ToolWorkspace.IMAGE, "extract_pdf_images", listOf("pdf", "embedded", "extract")),

        // Filters & Pixel Effects
        ToolDefinition("image_filters", "Image Filters", "Apply film looks like Noir, Warm, Cool, Vintage & Matte", ToolCategory.IMAGES, ToolWorkspace.IMAGE, "filters", listOf("noir", "warm", "vintage", "matte")),
        ToolDefinition("img_effects", "Image Effects", "21 effects: duotone, halftone, sketch, emboss, edges, posterize & more", ToolCategory.IMAGES, ToolWorkspace.IMAGE, "fx_studio", listOf("effects", "duotone", "halftone", "sketch")),
        ToolDefinition("img_grayscale", "Grayscale Image", "Convert a photo to black and white", ToolCategory.IMAGES, ToolWorkspace.IMAGE, "fx_grayscale", listOf("bw", "monochrome", "grayscale")),
        ToolDefinition("img_sepia", "Sepia Filter", "Warm vintage brown tones", ToolCategory.IMAGES, ToolWorkspace.IMAGE, "fx_sepia", listOf("vintage", "warm", "sepia")),
        ToolDefinition("img_invert", "Invert Colors", "Negative of an image", ToolCategory.IMAGES, ToolWorkspace.IMAGE, "fx_invert", listOf("negative", "invert")),
        ToolDefinition("img_duotone", "Duotone Effect", "Map shadows and highlights to two colors", ToolCategory.IMAGES, ToolWorkspace.IMAGE, "fx_duotone", listOf("two tone", "spotify", "duotone")),
        ToolDefinition("img_posterize", "Posterize Image", "Reduce to a few color levels", ToolCategory.IMAGES, ToolWorkspace.IMAGE, "fx_posterize", listOf("quantize", "posterize", "art")),
        ToolDefinition("img_threshold", "Black & White Threshold", "Pure black and white, adjustable cutoff", ToolCategory.IMAGES, ToolWorkspace.IMAGE, "fx_threshold", listOf("binary", "cutoff", "bw")),
        ToolDefinition("img_emboss", "Emboss Effect", "Raised relief look", ToolCategory.IMAGES, ToolWorkspace.IMAGE, "fx_emboss", listOf("relief", "3d", "emboss")),
        ToolDefinition("img_edge_detect", "Edge Detection", "Sobel edges: outlines of an image", ToolCategory.IMAGES, ToolWorkspace.IMAGE, "fx_edges", listOf("sobel", "outlines", "edges")),
        ToolDefinition("img_pencil_sketch", "Photo to Pencil Sketch", "Turn a photo into a pencil drawing", ToolCategory.IMAGES, ToolWorkspace.IMAGE, "fx_sketch", listOf("drawing", "sketch", "pencil")),
        ToolDefinition("img_halftone", "Halftone Generator", "Comic-style dot screens", ToolCategory.IMAGES, ToolWorkspace.IMAGE, "fx_halftone", listOf("dots", "comic", "pop art")),
        ToolDefinition("img_pixel_art", "Pixelate Image", "Blocky pixel-art look for the whole image", ToolCategory.IMAGES, ToolWorkspace.IMAGE, "fx_pixelate_all", listOf("8bit", "mosaic", "pixel art")),
        ToolDefinition("img_colorize", "Colorize Image", "Tint a whole image with one color", ToolCategory.IMAGES, ToolWorkspace.IMAGE, "fx_colorize", listOf("tint", "monotone", "colorize")),
        ToolDefinition("img_vignette", "Vignette", "Darken the edges to focus attention", ToolCategory.IMAGES, ToolWorkspace.IMAGE, "fx_vignette", listOf("edges", "dark", "vignette")),
        ToolDefinition("img_film_grain", "Film Grain", "Add analog grain and noise", ToolCategory.IMAGES, ToolWorkspace.IMAGE, "fx_grain", listOf("analog", "noise", "film")),
        ToolDefinition("img_blur", "Blur Image", "Blur a whole image (for backgrounds)", ToolCategory.IMAGES, ToolWorkspace.IMAGE, "fx_blur", listOf("gaussian", "soft", "blur")),
        ToolDefinition("img_sharpen", "Sharpen Image", "Crisper detail", ToolCategory.IMAGES, ToolWorkspace.IMAGE, "fx_sharpen", listOf("crisp", "unsharp", "detail")),
        ToolDefinition("img_gamma", "Gamma Correction", "Brighten or darken midtones", ToolCategory.IMAGES, ToolWorkspace.IMAGE, "fx_gamma", listOf("midtones", "exposure", "gamma")),
        ToolDefinition("img_hue_shift", "Hue Shift", "Rotate every color around the color wheel", ToolCategory.IMAGES, ToolWorkspace.IMAGE, "fx_hue_shift", listOf("hue", "color wheel", "shift")),
        ToolDefinition("img_solarize", "Solarize", "Partially inverted, surreal tones", ToolCategory.IMAGES, ToolWorkspace.IMAGE, "fx_solarize", listOf("surreal", "solarize")),
        ToolDefinition("img_color_blind_check", "Color Blindness Check (Image)", "Preview a screenshot or chart under four types of color blindness", ToolCategory.IMAGES, ToolWorkspace.IMAGE, "fx_colorblind", listOf("accessibility", "wcag", "protanopia")),
        ToolDefinition("img_color_blind_sim", "Color Blindness Simulator", "See images and palettes as people with color vision deficiencies do", ToolCategory.IMAGES, ToolWorkspace.IMAGE, "fx_colorblind", listOf("deuteranopia", "tritanopia", "colorblind")),

        // Redact, Watermark, Cutouts, Borders & Mockups
        ToolDefinition("img_blur_redact", "Blur & Redact", "Hide faces, names and numbers before sharing", ToolCategory.IMAGES, ToolWorkspace.IMAGE, "redact_region", listOf("censor", "privacy", "blur", "hide")),
        ToolDefinition("img_pixelate_region", "Pixelate", "Pixelate selected areas of an image", ToolCategory.IMAGES, ToolWorkspace.IMAGE, "pixelate_region", listOf("censor", "mosaic", "pixelate")),
        ToolDefinition("image_watermark", "Image Watermark", "Stamp text across one or many images", ToolCategory.IMAGES, ToolWorkspace.IMAGE, "watermark", listOf("copyright", "stamp", "text"), commonTask = true),
        ToolDefinition("img_remove_watermark", "Remove Watermark from Image", "Cover a watermark, logo or object and fill from surrounding pixels", ToolCategory.IMAGES, ToolWorkspace.IMAGE, "watermark_remove", listOf("inpaint", "erase", "remove watermark")),
        ToolDefinition("remove_solid_bg", "Remove Solid Background", "Make plain or white backgrounds transparent for logos & products", ToolCategory.IMAGES, ToolWorkspace.IMAGE, "remove_bg", listOf("transparent", "cutout", "chroma"), commonTask = true),
        ToolDefinition("img_remove_white_bg", "Remove White Background", "Turn white pixels transparent, including inside letters", ToolCategory.IMAGES, ToolWorkspace.IMAGE, "remove_white_bg", listOf("white", "transparent", "logo")),
        ToolDefinition("img_signature_extractor", "Signature Extractor", "Lift a handwritten signature off paper as a transparent PNG", ToolCategory.IMAGES, ToolWorkspace.IMAGE, "signature_extract", listOf("signature", "ink", "transparent")),
        ToolDefinition("img_green_screen", "Green Screen Remover", "Chroma-key green or blue backgrounds with spill suppression", ToolCategory.IMAGES, ToolWorkspace.IMAGE, "green_screen", listOf("chroma key", "green screen", "blue screen")),
        ToolDefinition("img_border_frame", "Add Border & Frame", "Borders, padding, shadows and a background around photos", ToolCategory.IMAGES, ToolWorkspace.IMAGE, "border_frame", listOf("border", "frame", "padding")),
        ToolDefinition("img_rounded_corners", "Rounded Corners", "Round the corners of any image (transparent PNG)", ToolCategory.IMAGES, ToolWorkspace.IMAGE, "rounded_corners", listOf("radius", "corners", "png")),
        ToolDefinition("img_circle_crop", "Circle Crop", "Crop to a circle, for avatars and profile photos", ToolCategory.IMAGES, ToolWorkspace.IMAGE, "circle_crop", listOf("avatar", "round", "profile")),
        ToolDefinition("img_browser_mockup", "Browser Mockup", "Put a screenshot in a browser window", ToolCategory.IMAGES, ToolWorkspace.IMAGE, "mockup_browser", listOf("browser", "chrome", "mockup")),
        ToolDefinition("img_macos_frame", "macOS Window Frame", "Screenshot in a macOS window with traffic lights", ToolCategory.IMAGES, ToolWorkspace.IMAGE, "mockup_macos", listOf("mac", "window", "traffic lights")),
        ToolDefinition("img_windows_frame", "Windows Window Frame", "Screenshot in a Windows-style title bar", ToolCategory.IMAGES, ToolWorkspace.IMAGE, "mockup_windows", listOf("windows", "desktop", "title bar")),
        ToolDefinition("img_phone_mockup", "Phone Mockup", "Screenshot inside a modern phone frame", ToolCategory.IMAGES, ToolWorkspace.IMAGE, "mockup_phone", listOf("iphone", "android", "device")),
        ToolDefinition("img_laptop_mockup", "Laptop Mockup", "Screenshot on a laptop screen", ToolCategory.IMAGES, ToolWorkspace.IMAGE, "mockup_laptop", listOf("macbook", "laptop", "mockup")),

        // Inspect, Combine, Split, Compare, GIFs, Memes & Icons
        ToolDefinition("img_viewer", "Image Viewer", "Zoom, pan and inspect images locally", ToolCategory.IMAGES, ToolWorkspace.IMAGE, "img_viewer", listOf("zoom", "pan", "view")),
        ToolDefinition("img_dimensions", "Image Dimensions", "Width, height, aspect ratio and megapixels", ToolCategory.IMAGES, ToolWorkspace.IMAGE, "img_dimensions", listOf("size", "resolution", "megapixels")),
        ToolDefinition("image_palette", "Color Extractor", "Pull the dominant colors out of an image", ToolCategory.IMAGES, ToolWorkspace.IMAGE, "palette", listOf("dominant", "swatch", "colors")),
        ToolDefinition("img_palette_css", "Palette from Image", "Turn a photo into a CSS-ready palette", ToolCategory.IMAGES, ToolWorkspace.IMAGE, "palette_css", listOf("css variables", "palette", "colors")),
        ToolDefinition("img_splitter", "Image Splitter", "Cut an image into a grid of tiles", ToolCategory.IMAGES, ToolWorkspace.IMAGE, "img_split", listOf("grid", "tiles", "instagram grid")),
        ToolDefinition("img_combiner", "Image Combiner", "Join images side by side or stacked", ToolCategory.IMAGES, ToolWorkspace.IMAGE, "img_combine", listOf("join", "merge", "collage")),
        ToolDefinition("img_stitch_vertical", "Stitch Screenshots (Vertical)", "Combine screenshots into one long image", ToolCategory.IMAGES, ToolWorkspace.IMAGE, "stitch_vertical", listOf("scroll", "long screenshot", "vertical")),
        ToolDefinition("img_stitch_horizontal", "Stitch Images (Side by Side)", "Join images left to right", ToolCategory.IMAGES, ToolWorkspace.IMAGE, "stitch_horizontal", listOf("side by side", "horizontal", "join")),
        ToolDefinition("img_contact_sheet", "Contact Sheet", "Lay out many images in a captioned grid", ToolCategory.IMAGES, ToolWorkspace.IMAGE, "contact_sheet", listOf("grid", "captions", "proof sheet")),
        ToolDefinition("img_compare", "Image Compare", "Compare two images with a slider or difference view", ToolCategory.IMAGES, ToolWorkspace.IMAGE, "img_compare", listOf("diff", "before after", "slider")),
        ToolDefinition("img_sprite_sheet", "Sprite Sheet Generator", "Pack icons or frames into one PNG with CSS and JSON", ToolCategory.IMAGES, ToolWorkspace.IMAGE, "sprite_sheet", listOf("sprites", "game", "css", "json")),
        ToolDefinition("img_gif_maker", "GIF Maker", "Animated GIFs from a sequence of images", ToolCategory.IMAGES, ToolWorkspace.IMAGE, "gif_maker", listOf("animate", "gif89a", "frames")),
        ToolDefinition("img_gif_frames", "GIF Frame Extractor", "Split an animated GIF into individual frames", ToolCategory.IMAGES, ToolWorkspace.IMAGE, "gif_frames", listOf("extract", "gif", "png frames")),
        ToolDefinition("img_meme_generator", "Meme Generator", "Classic top and bottom text on any image", ToolCategory.IMAGES, ToolWorkspace.IMAGE, "meme_gen", listOf("meme", "impact", "funny")),
        ToolDefinition("img_add_caption", "Add Caption to Image", "A clean caption bar above or below an image", ToolCategory.IMAGES, ToolWorkspace.IMAGE, "add_caption", listOf("caption", "bar", "label")),
        ToolDefinition("img_add_text", "Add Text to Image", "Place text with outline, font and position on a photo", ToolCategory.IMAGES, ToolWorkspace.IMAGE, "add_text", listOf("typography", "overlay", "text")),
        ToolDefinition("img_to_ascii", "Image to ASCII Art", "Text art from an image, plain or Unicode blocks", ToolCategory.IMAGES, ToolWorkspace.IMAGE, "img_ascii", listOf("ascii", "unicode", "text art")),
        ToolDefinition("image_to_base64", "Image to Base64", "Encode an image as a Base64 data URI for HTML or CSS", ToolCategory.IMAGES, ToolWorkspace.IMAGE, "to_base64", listOf("dataurl", "encode", "base64")),
        ToolDefinition("img_favicon_gen", "Favicon Generator", "favicon.ico, PNG favicons, Apple touch and PWA icons", ToolCategory.IMAGES, ToolWorkspace.IMAGE, "favicon_gen", listOf("favicon", "ico", "pwa", "apple touch")),
        ToolDefinition("img_text_favicon", "Letter / Emoji Favicon", "A favicon from a letter, initials or an emoji", ToolCategory.IMAGES, ToolWorkspace.IMAGE, "text_favicon", listOf("emoji", "initials", "favicon")),
        ToolDefinition("img_to_ico", "Image to ICO", "Convert PNG, JPG or SVG to a multi-size .ico file", ToolCategory.IMAGES, ToolWorkspace.IMAGE, "img_to_ico", listOf("ico", "windows icon", "favicon")),
        ToolDefinition("img_app_icon_gen", "App Icon Generator", "Every iOS and Android launcher icon size from one image", ToolCategory.IMAGES, ToolWorkspace.IMAGE, "app_icon_gen", listOf("launcher", "ios", "android", "mipmap")),

        // Procedural Generators & Camera
        ToolDefinition("img_placeholder_gen", "Placeholder Image Generator", "Dummy images of any size as PNG, JPG or WebP", ToolCategory.IMAGES, ToolWorkspace.IMAGE, "placeholder_gen", listOf("dummy", "wireframe", "placeholder")),
        ToolDefinition("img_bg_generator", "Background Generator", "Wallpapers: mesh, gradients, noise and patterns at any size", ToolCategory.IMAGES, ToolWorkspace.IMAGE, "bg_gen", listOf("wallpaper", "background", "gradient")),
        ToolDefinition("img_mesh_gradient", "Mesh Gradient Generator", "Soft, blended multi-color gradients", ToolCategory.IMAGES, ToolWorkspace.IMAGE, "mesh_grad", listOf("mesh", "aura", "gradient")),
        ToolDefinition("img_pattern_gen", "Pattern Generator", "Dots, grids, stripes, waves and checkerboard patterns", ToolCategory.IMAGES, ToolWorkspace.IMAGE, "pattern_gen", listOf("dots", "grid", "stripes", "waves")),
        ToolDefinition("img_noise_texture", "Noise Texture Generator", "Grainy textures as PNG", ToolCategory.IMAGES, ToolWorkspace.IMAGE, "noise_tex", listOf("grain", "texture", "noise")),
        ToolDefinition("img_css_pattern", "CSS Pattern Generator", "Patterns you can copy as pure CSS backgrounds", ToolCategory.IMAGES, ToolWorkspace.IMAGE, "css_pattern", listOf("css", "background-image", "pattern")),
        ToolDefinition("img_webcam_photo", "Webcam Photo", "Take photos with your camera, with a countdown", ToolCategory.IMAGES, ToolWorkspace.IMAGE, "webcam_photo", listOf("camera", "selfie", "countdown")),

        // ==================== 02. PDF (All 64 JellyKit PDF Tools) ====================
        // Core, Featured & Popular
        ToolDefinition("pdf_editor", "PDF Editor", "Add text, images and signatures, fill forms, organize pages and redact PDFs", ToolCategory.PDF, ToolWorkspace.PDF, "sign", listOf("annotate", "sign", "edit"), featured = true, topRank = 2),
        ToolDefinition("pdf_studio", "PDF Studio", "Organize, annotate, sign and watermark, all in one workspace", ToolCategory.PDF, ToolWorkspace.PDF, "studio", listOf("workspace", "pages", "organize", "rotate", "duplicate", "blank", "extract"), featured = true, topRank = 5),
        ToolDefinition("merge_pdf", "Merge PDF", "Combine multiple PDFs in any order", ToolCategory.PDF, ToolWorkspace.PDF, "merge", listOf("combine", "join", "concat"), topRank = 6, quickAction = true),
        ToolDefinition("compress_pdf", "Compress PDF", "Reduce PDF file size locally", ToolCategory.PDF, ToolWorkspace.PDF, "compress", listOf("shrink", "reduce", "smaller"), featured = true, topRank = 7, quickAction = true),
        ToolDefinition("split_pdf", "Split PDF", "Split by ranges, every page or every N pages, or remove individual pages visually", ToolCategory.PDF, ToolWorkspace.PDF, "split", listOf("ranges", "separate", "remove", "pages", "fullscreen", "zoom"), quickAction = true),
        ToolDefinition("images_to_pdf", "Images to PDF", "Combine images into a single PDF with live page preview, rotation & custom filename", ToolCategory.PDF, ToolWorkspace.PDF, "images_to_pdf", listOf("jpg to pdf", "png to pdf", "scan", "preview", "rename", "rotate")),
        ToolDefinition("pdf_to_images", "PDF to Images", "Render pages to PNG, JPEG or WebP at up to 300 DPI", ToolCategory.PDF, ToolWorkspace.PDF, "pdf_to_images", listOf("pdf to jpg", "render", "export"), commonTask = true),
        ToolDefinition("pdf_viewer", "PDF Viewer", "Fast, private PDF reading with zoom and search", ToolCategory.PDF, ToolWorkspace.PDF, "viewer", listOf("read", "open", "view")),
        ToolDefinition("pdf_presentation", "PDF Presentation Mode", "Full-screen slides with navigation and pinch zoom", ToolCategory.PDF, ToolWorkspace.PDF, "pdf_presentation", listOf("slides", "slideshow", "present", "fullscreen")),

        // Page Organization & Layout
        ToolDefinition("extract_pdf_pages", "Extract Pages", "Pick pages and save them as a new PDF", ToolCategory.PDF, ToolWorkspace.PDF, "extract", listOf("select", "pages")),
        ToolDefinition("delete_pdf_pages", "Delete Pages", "Remove unwanted pages", ToolCategory.PDF, ToolWorkspace.PDF, "delete", listOf("remove", "trim")),
        ToolDefinition("pdf_remove_range", "Remove Pages by Range", "Drop page ranges like 2-4, 9", ToolCategory.PDF, ToolWorkspace.PDF, "delete", listOf("range", "drop", "delete")),
        ToolDefinition("pdf_reorder", "Reorder Pages", "Move pages into a new order", ToolCategory.PDF, ToolWorkspace.PDF, "pdf_reorder", listOf("sort", "arrange", "reorder")),
        ToolDefinition("rotate_pdf_pages", "Rotate Pages", "Turn individual pages or all of them", ToolCategory.PDF, ToolWorkspace.PDF, "rotate", listOf("orientation", "turn", "individual")),
        ToolDefinition("duplicate_pdf_pages", "Duplicate Pages", "Copy pages within a document", ToolCategory.PDF, ToolWorkspace.PDF, "duplicate", listOf("clone", "copy")),
        ToolDefinition("pdf_reverse", "Reverse Pages", "Flip the page order", ToolCategory.PDF, ToolWorkspace.PDF, "pdf_reverse", listOf("invert order", "flip", "reverse")),
        ToolDefinition("pdf_organizer", "Page Organizer", "Visual page grid for any document", ToolCategory.PDF, ToolWorkspace.PDF, "studio", listOf("grid", "organize", "thumbnails")),
        ToolDefinition("pdf_extract_odd_even", "Extract Odd or Even Pages", "Split out odd or even pages (e.g. for duplex scans)", ToolCategory.PDF, ToolWorkspace.PDF, "pdf_odd_even", listOf("odd", "even", "duplex")),
        ToolDefinition("pdf_interleave", "Merge Front & Back Scans", "Interleave two PDFs: front 1, back 1, front 2…", ToolCategory.PDF, ToolWorkspace.PDF, "pdf_interleave", listOf("duplex", "front back", "scan", "interleave")),
        ToolDefinition("pdf_nup", "N-up PDF (Pages per Sheet)", "Put 2, 4, 6, 9 or 16 pages on each sheet to save paper", ToolCategory.PDF, ToolWorkspace.PDF, "pdf_nup", listOf("2-up", "4-up", "grid", "impose")),
        ToolDefinition("pdf_booklet", "PDF Booklet Maker", "Impose pages for printing and folding into a booklet", ToolCategory.PDF, ToolWorkspace.PDF, "pdf_booklet", listOf("saddle stitch", "zine", "fold", "booklet")),
        ToolDefinition("pdf_crop", "Crop PDF", "Trim page margins, with automatic white-space detection", ToolCategory.PDF, ToolWorkspace.PDF, "pdf_crop", listOf("trim", "margins", "whitespace")),
        ToolDefinition("pdf_resize", "Resize PDF Pages", "Scale pages to A4, Letter, A3, A5 or Legal", ToolCategory.PDF, ToolWorkspace.PDF, "pdf_resize", listOf("a4", "letter", "scale", "paper size")),
        ToolDefinition("pdf_margins", "Add Margins to PDF", "Add white space around pages for binding or notes", ToolCategory.PDF, ToolWorkspace.PDF, "pdf_margins", listOf("padding", "binding", "whitespace")),

        // Annotate, Sign, Redact, Stamps & Forms
        ToolDefinition("pdf_annotate", "PDF Annotator", "Highlight, underline, draw and comment", ToolCategory.PDF, ToolWorkspace.PDF, "pdf_annotate", listOf("highlight", "underline", "comment", "markup")),
        ToolDefinition("sign_pdf", "Sign PDF", "Draw or type a signature and place it", ToolCategory.PDF, ToolWorkspace.PDF, "sign", listOf("signature", "autograph"), commonTask = true),
        ToolDefinition("pdf_redact", "Redact PDF (secure)", "Black out text so it's truly removed, search or draw, then flatten", ToolCategory.PDF, ToolWorkspace.PDF, "pdf_redact", listOf("censor", "black out", "privacy", "sanitize")),
        ToolDefinition("watermark_pdf", "Add Watermark", "Stamp text diagonally across pages", ToolCategory.PDF, ToolWorkspace.PDF, "watermark", listOf("confidential", "draft", "stamp")),
        ToolDefinition("pdf_remove_watermark", "Remove PDF Watermark", "Find and remove watermarks, stamps and overlays added to PDF pages", ToolCategory.PDF, ToolWorkspace.PDF, "pdf_remove_watermark", listOf("clean", "strip watermark", "stamp")),
        ToolDefinition("page_numbers_pdf", "Add Page Numbers", "Number pages with your choice of format and position", ToolCategory.PDF, ToolWorkspace.PDF, "page_numbers", listOf("footer", "numbering")),
        ToolDefinition("pdf_header_footer", "PDF Header & Footer", "Add file name, dates and page numbers to the top and bottom", ToolCategory.PDF, ToolWorkspace.PDF, "pdf_header_footer", listOf("header", "footer", "running head")),
        ToolDefinition("pdf_add_date", "Add Date to PDF", "Stamp today's (or any) date on every page", ToolCategory.PDF, ToolWorkspace.PDF, "pdf_add_date", listOf("date", "timestamp", "stamp")),
        ToolDefinition("pdf_bates", "Bates Numbering", "Sequential legal numbering like ACME-000001", ToolCategory.PDF, ToolWorkspace.PDF, "pdf_bates", listOf("legal", "discovery", "sequential", "bates")),
        ToolDefinition("pdf_flatten", "Flatten PDF Form", "Turn filled-in form fields into fixed page content", ToolCategory.PDF, ToolWorkspace.PDF, "pdf_flatten", listOf("acroform", "lock fields", "flatten")),

        // Metadata, Inspection, Extraction & Comparison
        ToolDefinition("pdf_metadata", "PDF Metadata", "View and edit title, author and document info", ToolCategory.PDF, ToolWorkspace.PDF, "pdf_metadata", listOf("title", "author", "properties", "info")),
        ToolDefinition("pdf_remove_metadata", "Remove PDF Metadata", "Strip author, software and XMP metadata", ToolCategory.PDF, ToolWorkspace.PDF, "pdf_remove_metadata", listOf("privacy", "xmp", "strip", "clean")),
        ToolDefinition("pdf_size_analyzer", "PDF Size Analyzer", "See what makes a PDF large: images, fonts, pages", ToolCategory.PDF, ToolWorkspace.PDF, "pdf_size_analyzer", listOf("audit", "bytes", "bloat", "size")),
        ToolDefinition("pdf_extract_images", "Extract PDF Images", "Save the images embedded inside a PDF", ToolCategory.PDF, ToolWorkspace.PDF, "pdf_extract_images", listOf("embedded", "images", "extract")),
        ToolDefinition("pdf_screenshot", "PDF Screenshot", "Capture a region of a page as a crisp PNG", ToolCategory.PDF, ToolWorkspace.PDF, "pdf_screenshot", listOf("snapshot", "clip", "region", "png")),
        ToolDefinition("pdf_compare", "Compare PDFs", "Side-by-side, split slider and difference views with per-page change scores", ToolCategory.PDF, ToolWorkspace.PDF, "pdf_compare", listOf("diff", "compare", "changes")),
        ToolDefinition("pdf_structure", "PDF Structure Inspector", "Version, pages, fonts, attachments, color spaces and annotations", ToolCategory.PDF, ToolWorkspace.PDF, "pdf_structure", listOf("structure", "inspect", "diagnostics")),
        ToolDefinition("pdf_page_counter", "PDF Page Counter", "How many pages: plus paper sizes and orientation", ToolCategory.PDF, ToolWorkspace.PDF, "pdf_page_counter", listOf("count", "pages", "orientation")),
        ToolDefinition("pdf_page_dimensions", "PDF Page Size & Orientation", "Exact size, paper name, rotation and boxes for every page", ToolCategory.PDF, ToolWorkspace.PDF, "pdf_page_dimensions", listOf("mediabox", "cropbox", "dimensions", "a4")),
        ToolDefinition("pdf_version", "PDF Version Checker", "PDF version, encryption, tagging and fast web view", ToolCategory.PDF, ToolWorkspace.PDF, "pdf_version", listOf("linearized", "tagged", "pdf version")),
        ToolDefinition("pdf_fonts", "PDF Font Inspector", "Which fonts are used, embedded or substituted", ToolCategory.PDF, ToolWorkspace.PDF, "pdf_fonts", listOf("fonts", "embedded", "typeface")),
        ToolDefinition("pdf_attachments", "PDF Attachment Extractor", "List and save files embedded inside a PDF", ToolCategory.PDF, ToolWorkspace.PDF, "pdf_attachments", listOf("embedded files", "attachments", "extract")),
        ToolDefinition("pdf_color_space", "PDF Color Space Inspector", "Image color spaces (RGB, CMYK, gray) and annotation types", ToolCategory.PDF, ToolWorkspace.PDF, "pdf_color_space", listOf("cmyk", "rgb", "color space", "prepress")),
        ToolDefinition("pdf_word_counter", "PDF Word Counter", "Words, characters, reading time and per-page counts", ToolCategory.PDF, ToolWorkspace.PDF, "pdf_word_counter", listOf("words", "characters", "reading time")),

        // Conversions From & To PDF + LaTeX
        ToolDefinition("pdf_to_text", "PDF to Text", "Extract the text layer from every page", ToolCategory.PDF, ToolWorkspace.PDF, "to_text", listOf("extract text", "copy"), commonTask = true),
        ToolDefinition("pdf_to_html", "PDF to HTML", "Convert the text layer into simple semantic HTML", ToolCategory.PDF, ToolWorkspace.PDF, "pdf_to_html", listOf("html", "semantic", "web")),
        ToolDefinition("pdf_to_webp", "PDF to WebP", "Render pages as WebP images", ToolCategory.PDF, ToolWorkspace.PDF, "pdf_to_webp", listOf("webp", "render", "export")),
        ToolDefinition("pdf_to_jpg", "PDF to JPG", "Render pages as JPEG images", ToolCategory.PDF, ToolWorkspace.PDF, "pdf_to_jpg", listOf("jpg", "jpeg", "render")),
        ToolDefinition("pdf_to_png", "PDF to PNG", "Render pages as lossless PNG images", ToolCategory.PDF, ToolWorkspace.PDF, "pdf_to_png", listOf("png", "lossless", "render")),
        ToolDefinition("text_to_pdf", "Text to PDF", "Turn plain text into a clean, paginated PDF", ToolCategory.PDF, ToolWorkspace.PDF, "text_to_pdf", listOf("txt", "plain text", "document")),
        ToolDefinition("markdown_to_pdf", "Markdown to PDF", "Print Markdown as a styled PDF", ToolCategory.PDF, ToolWorkspace.PDF, "markdown_to_pdf", listOf("md", "markdown", "print")),
        ToolDefinition("word_to_pdf", "Word to PDF", "Convert Word documents (DOCX) to PDF with selectable text", ToolCategory.PDF, ToolWorkspace.PDF, "docx_to_pdf", listOf("docx", "word", "office")),
        ToolDefinition("pptx_to_pdf", "PowerPoint to PDF", "Convert PowerPoint slides (PPTX) to a PDF, one slide per page", ToolCategory.PDF, ToolWorkspace.PDF, "pptx_to_pdf", listOf("pptx", "slides", "powerpoint")),
        ToolDefinition("excel_to_pdf", "Excel to PDF", "Convert Excel spreadsheets (XLSX) and CSV files to PDF", ToolCategory.PDF, ToolWorkspace.PDF, "xlsx_to_pdf", listOf("xlsx", "csv", "spreadsheet", "excel")),
        ToolDefinition("html_to_pdf", "HTML to PDF", "Convert sanitized HTML into a clean paginated PDF", ToolCategory.PDF, ToolWorkspace.PDF, "html_to_pdf", listOf("html", "webpage", "print")),
        ToolDefinition("pdf_latex_editor", "LaTeX Editor", "Write LaTeX and compile real selectable-text PDFs locally", ToolCategory.PDF, ToolWorkspace.PDF, "latex_to_pdf", listOf("tex", "latex", "math", "academic")),

        // Security & Permissions
        ToolDefinition("protect_pdf", "Protect PDF", "Encrypt a PDF with a password (AES-256)", ToolCategory.PDF, ToolWorkspace.PDF, "protect", listOf("encrypt", "lock", "password"), commonTask = true),
        ToolDefinition("unlock_pdf", "Unlock PDF", "Remove a PDF's password or printing/copying restrictions", ToolCategory.PDF, ToolWorkspace.PDF, "unlock", listOf("decrypt", "unprotect"), topRank = 14),
        ToolDefinition("pdf_change_password", "Change PDF Password", "Replace the password or permissions of a protected PDF", ToolCategory.PDF, ToolWorkspace.PDF, "pdf_change_password", listOf("update password", "re-encrypt", "aes")),
        ToolDefinition("pdf_restrict", "Restrict PDF Permissions", "Block copying, editing or printing without an open password", ToolCategory.PDF, ToolWorkspace.PDF, "pdf_restrict", listOf("permissions", "no print", "no copy")),

        // ==================== 03. DATA ====================
        ToolDefinition("csv_studio", "CSV Studio", "Explore, profile, clean, chart & export tabular CSV data", ToolCategory.DATA, ToolWorkspace.DATA, "csv_studio", listOf("spreadsheet", "table", "excel"), featured = true, topRank = 12, quickAction = true),
        ToolDefinition("json_studio", "JSON Studio", "Format, validate, minify, flatten & convert JSON locally", ToolCategory.DATA, ToolWorkspace.DATA, "json_studio", listOf("json", "pretty", "lint"), featured = true, quickAction = true),
        ToolDefinition("csv_analyzer", "CSV Analyzer", "Column types, min/max/mean/median statistics & completeness", ToolCategory.DATA, ToolWorkspace.DATA, "csv_analyzer", listOf("stats", "profile", "summary")),
        ToolDefinition("csv_cleaner", "CSV Cleaner", "Trim whitespace, drop duplicates, remove blank rows & normalize", ToolCategory.DATA, ToolWorkspace.DATA, "csv_cleaner", listOf("dedupe", "clean", "trim")),
        ToolDefinition("csv_charts", "CSV Charts & Export", "Plot Bar or Line charts and export with data snapshot to Excel (.xlsx), PDF, PNG, SVG & HTML", ToolCategory.DATA, ToolWorkspace.DATA, "csv_charts", listOf("graph", "plot", "bar", "line", "excel", "xlsx", "pdf", "svg", "export")),
        ToolDefinition("duplicate_row_finder", "Duplicate Row Finder", "Detect, count & remove exact duplicate rows in CSV", ToolCategory.DATA, ToolWorkspace.DATA, "csv_dedupe", listOf("unique", "distinct")),
        ToolDefinition("missing_value_analyzer", "Missing Value Analyzer", "Inspect empty & null cells per column at a glance", ToolCategory.DATA, ToolWorkspace.DATA, "csv_missing", listOf("null", "empty", "completeness")),
        ToolDefinition("column_splitter", "Column Splitter", "Split one CSV column into multiple columns by delimiter", ToolCategory.DATA, ToolWorkspace.DATA, "csv_split_col", listOf("delimiter", "parse")),
        ToolDefinition("csv_to_json", "CSV to JSON", "Convert tabular CSV data into structured JSON objects", ToolCategory.DATA, ToolWorkspace.DATA, "csv_to_json", listOf("convert", "transform")),
        ToolDefinition("json_to_csv", "JSON to CSV", "Flatten JSON arrays into spreadsheet-ready CSV", ToolCategory.DATA, ToolWorkspace.DATA, "json_to_csv", listOf("export", "table")),
        ToolDefinition("json_flatten", "JSON Flattener", "Flatten nested JSON into dot-notation key/value pairs", ToolCategory.DATA, ToolWorkspace.DATA, "json_flatten", listOf("nested", "keys")),
        ToolDefinition("yaml_json", "YAML ⇄ JSON", "Convert seamlessly between YAML and JSON both ways", ToolCategory.DATA, ToolWorkspace.DATA, "yaml_json", listOf("config", "yml")),
        ToolDefinition("xml_json", "XML ⇄ JSON", "Convert XML documents into formatted JSON and back", ToolCategory.DATA, ToolWorkspace.DATA, "xml_json", listOf("soap", "markup")),
        ToolDefinition("csv_to_sql", "CSV to SQL Inserts", "Generate SQL CREATE TABLE & INSERT statements from CSV", ToolCategory.DATA, ToolWorkspace.DATA, "csv_to_sql", listOf("database", "seed")),

        // ==================== 04. DEVELOPER ====================
        ToolDefinition("regex_tester", "Regex Tester", "Live match highlighting, capture groups, flags, replace & presets", ToolCategory.DEVELOPER, ToolWorkspace.DEVELOPER, "regex", listOf("regexp", "pattern", "match"), featured = true, topRank = 20),
        ToolDefinition("diff_checker", "Diff Checker", "Compare text, JSON or code line-by-line with color highlights", ToolCategory.DEVELOPER, ToolWorkspace.DEVELOPER, "diff", listOf("compare", "patch", "changes")),
        ToolDefinition("jwt_decoder", "JWT Decoder & Verifier", "Decode JWT header & claims and verify HS256/384/512 signatures", ToolCategory.DEVELOPER, ToolWorkspace.DEVELOPER, "jwt", listOf("token", "auth", "oauth", "hmac")),
        ToolDefinition("base64_codec", "Base64 Encoder / Decoder", "Encode & decode Base64 and URL-safe Base64 strings", ToolCategory.DEVELOPER, ToolWorkspace.DEVELOPER, "base64", listOf("b64", "encode", "decode")),
        ToolDefinition("url_codec", "URL Encoder & Query Parser", "Percent-encode/decode URLs and inspect query parameters", ToolCategory.DEVELOPER, ToolWorkspace.DEVELOPER, "url", listOf("uri", "querystring", "percent")),
        ToolDefinition("html_codec", "HTML Entity Encoder / Decoder", "Escape & unescape HTML entities (&amp;, &lt;, &#x27;)", ToolCategory.DEVELOPER, ToolWorkspace.DEVELOPER, "html", listOf("escape", "entities")),
        ToolDefinition("hash_generator", "Hash Generator", "Compute MD5, SHA-1, SHA-256, SHA-384, SHA-512, CRC32 & HMAC", ToolCategory.DEVELOPER, ToolWorkspace.DEVELOPER, "hash", listOf("sha256", "md5", "checksum", "digest")),
        ToolDefinition("uuid_generator", "UUID v4 / v7 & NanoID", "Generate bulk RFC UUID v4, time-ordered v7 and custom NanoIDs", ToolCategory.DEVELOPER, ToolWorkspace.DEVELOPER, "uuid", listOf("guid", "nanoid", "id")),
        ToolDefinition("timestamp_converter", "Unix Timestamp Converter", "Convert Unix epoch seconds/ms, ISO 8601 and local/UTC dates", ToolCategory.DEVELOPER, ToolWorkspace.DEVELOPER, "timestamp", listOf("epoch", "iso", "date", "time")),
        ToolDefinition("sql_formatter", "SQL Formatter & Minifier", "Beautify or minify SQL queries with keyword formatting", ToolCategory.DEVELOPER, ToolWorkspace.DEVELOPER, "sql", listOf("query", "postgres", "mysql")),
        ToolDefinition("yaml_formatter", "YAML Formatter & Validator", "Validate, indent and convert YAML configurations", ToolCategory.DEVELOPER, ToolWorkspace.DEVELOPER, "yaml", listOf("yml", "kubernetes", "docker")),
        ToolDefinition("xml_formatter", "XML Formatter & Minifier", "Pretty-print or compress XML and SVG markup", ToolCategory.DEVELOPER, ToolWorkspace.DEVELOPER, "xml", listOf("svg", "indent")),
        ToolDefinition("css_minifier", "CSS Formatter & Minifier", "Beautify or minify stylesheets locally", ToolCategory.DEVELOPER, ToolWorkspace.DEVELOPER, "css", listOf("stylesheet", "compress")),
        ToolDefinition("cron_parser", "Cron Expression Parser", "Explain 5-field cron schedules in plain English", ToolCategory.DEVELOPER, ToolWorkspace.DEVELOPER, "cron", listOf("schedule", "crontab", "job")),
        ToolDefinition("number_base", "Number Base Converter", "Convert instantaneously between Binary, Octal, Decimal & Hex", ToolCategory.DEVELOPER, ToolWorkspace.DEVELOPER, "base", listOf("bin", "hex", "oct", "dec")),
        ToolDefinition("chmod_calc", "Chmod Calculator", "Interactive Unix file permission matrix (755, rwxr-xr-x)", ToolCategory.DEVELOPER, ToolWorkspace.DEVELOPER, "chmod", listOf("linux", "permissions", "octal")),
        ToolDefinition("cidr_subnet", "IP / CIDR Subnet Calculator", "Compute network, broadcast, netmask, host range & usable IPs", ToolCategory.DEVELOPER, ToolWorkspace.DEVELOPER, "cidr", listOf("ipv4", "network", "mask")),
        ToolDefinition("http_status", "HTTP Status Reference", "Searchable guide to all 1xx–5xx HTTP status codes", ToolCategory.DEVELOPER, ToolWorkspace.DEVELOPER, "http", listOf("rest", "api", "404", "500")),
        ToolDefinition("text_encoding", "ASCII / Binary / Hex / Morse", "Convert text to Binary, Hex, Unicode escapes or Morse code", ToolCategory.DEVELOPER, ToolWorkspace.DEVELOPER, "encoding", listOf("morse", "unicode", "ascii")),

        // ==================== 05. TEXT ====================
        ToolDefinition("markdown_editor", "Markdown Editor & Preview", "Write Markdown with live native rendered preview & HTML export", ToolCategory.TEXT, ToolWorkspace.TEXT, "markdown", listOf("md", "notes", "readme"), featured = true, topRank = 18),
        ToolDefinition("latex_editor", "LaTeX Math & Doc Editor", "Write LaTeX equations with instant Unicode math preview & PDF export", ToolCategory.TEXT, ToolWorkspace.TEXT, "latex", listOf("tex", "math", "equations"), featured = true),
        ToolDefinition("text_cleaner", "Text Cleaner", "Trim, collapse whitespace, dedupe, strip HTML & normalize text", ToolCategory.TEXT, ToolWorkspace.TEXT, "cleaner", listOf("trim", "strip", "format"), featured = true),
        ToolDefinition("text_analyzer", "Text Analyzer & Word Counter", "Live words, characters, sentences, paragraphs, bytes & reading time", ToolCategory.TEXT, ToolWorkspace.TEXT, "analyzer", listOf("word counter", "reading time", "chars"), quickAction = true),
        ToolDefinition("case_converter", "Case Converter", "UPPER, lower, Title, Sentence, camelCase, PascalCase, snake & kebab", ToolCategory.TEXT, ToolWorkspace.TEXT, "case", listOf("camel", "snake", "kebab", "title")),
        ToolDefinition("line_tools", "Line Sorter, Deduper & Reverser", "Sort A–Z/natural/length, dedupe, reverse, shuffle, number & strip blanks", ToolCategory.TEXT, ToolWorkspace.TEXT, "lines", listOf("sort", "duplicate", "reverse", "empty")),
        ToolDefinition("text_extractor", "Extract URLs, Emails & Hashtags", "Pull every URL, email address, #hashtag, @mention, IP or number", ToolCategory.TEXT, ToolWorkspace.TEXT, "extract", listOf("links", "emails", "hashtags", "scrape")),
        ToolDefinition("find_replace", "Find & Replace (Regex)", "Search and replace text with optional regex & case sensitivity", ToolCategory.TEXT, ToolWorkspace.TEXT, "replace", listOf("substitute", "search")),
        ToolDefinition("slug_generator", "URL Slug Generator", "Turn titles and headlines into clean SEO-friendly slugs", ToolCategory.TEXT, ToolWorkspace.TEXT, "slug", listOf("permalink", "seo")),
        ToolDefinition("lorem_ipsum", "Lorem Ipsum Generator", "Generate placeholder paragraphs, sentences or words instantly", ToolCategory.TEXT, ToolWorkspace.TEXT, "lorem", listOf("placeholder", "dummy")),
        ToolDefinition("word_frequency", "Word Frequency Analyzer", "Count and rank the most frequent words & n-grams in text", ToolCategory.TEXT, ToolWorkspace.TEXT, "frequency", listOf("keyword", "density")),
        ToolDefinition("text_cipher", "Caesar / ROT13 / Atbash Cipher", "Encode and decode classic substitution ciphers interactively", ToolCategory.TEXT, ToolWorkspace.TEXT, "cipher", listOf("rot13", "caesar", "atbash")),

        // ==================== 06. DESIGN ====================
        ToolDefinition("color_picker", "Color Picker & Converter", "Pick colors & convert HEX, RGB, HSL, HSV, OKLCH and CMYK", ToolCategory.DESIGN, ToolWorkspace.DESIGN, "picker", listOf("hex", "rgb", "hsl", "oklch"), featured = true, topRank = 13),
        ToolDefinition("gradient_generator", "Gradient Generator", "Build Linear, Radial & Conic CSS gradients with live preview", ToolCategory.DESIGN, ToolWorkspace.DESIGN, "gradient", listOf("css", "linear", "radial", "conic"), featured = true, topRank = 19),
        ToolDefinition("palette_generator", "Palette & Harmony Generator", "Generate complementary, analogous, triadic, shades & tints", ToolCategory.DESIGN, ToolWorkspace.DESIGN, "palette", listOf("harmony", "theme", "shades")),
        ToolDefinition("contrast_checker", "WCAG Contrast Checker", "Check WCAG 2.1 AA/AAA text & UI contrast ratios live", ToolCategory.DESIGN, ToolWorkspace.DESIGN, "contrast", listOf("accessibility", "a11y", "wcag")),
        ToolDefinition("shadow_generator", "Box-Shadow Generator", "Craft smooth layered CSS box-shadows with live visual preview", ToolCategory.DESIGN, ToolWorkspace.DESIGN, "shadow", listOf("elevation", "css")),
        ToolDefinition("border_radius", "Border Radius Studio", "Interactive per-corner border-radius designer with CSS export", ToolCategory.DESIGN, ToolWorkspace.DESIGN, "radius", listOf("corners", "squircle", "css")),
        ToolDefinition("type_scale", "Modular Type Scale & Clamp", "Generate responsive typographic scales & fluid CSS clamp()", ToolCategory.DESIGN, ToolWorkspace.DESIGN, "type_scale", listOf("typography", "clamp", "rem")),
        ToolDefinition("glassmorphism", "Glassmorphism Generator", "Preview frosted glass blur/opacity cards and copy CSS", ToolCategory.DESIGN, ToolWorkspace.DESIGN, "glass", listOf("blur", "frost", "backdrop")),
        ToolDefinition("color_blindness", "Color Blindness Simulator", "Preview any palette under Protanopia, Deuteranopia & Tritanopia", ToolCategory.DESIGN, ToolWorkspace.DESIGN, "blindness", listOf("a11y", "vision", "daltonism")),

        // ==================== 07. CAREER ====================
        ToolDefinition("resume_builder", "ATS Resume Builder", "Build a clean, recruiter-ready resume and export directly to PDF", ToolCategory.CAREER, ToolWorkspace.CAREER, "resume", listOf("cv", "job", "ats", "pdf"), featured = true),

        // ==================== 08. FILES ====================
        ToolDefinition("file_inspector", "File Inspector & Hex Viewer", "Inspect MIME, magic-byte signature, SHA-256 hash & raw Hex dump", ToolCategory.FILES, ToolWorkspace.FILES, "inspector", listOf("magic", "hex", "signature", "metadata"), featured = true, topRank = 17),
        ToolDefinition("zip_creator", "ZIP Creator", "Bundle multiple files into a compressed ZIP archive locally", ToolCategory.FILES, ToolWorkspace.FILES, "zip_create", listOf("archive", "compress", "bundle"), quickAction = true),
        ToolDefinition("zip_extractor", "ZIP Extractor & Browser", "Browse entries inside a ZIP archive and extract any file", ToolCategory.FILES, ToolWorkspace.FILES, "zip_extract", listOf("unzip", "decompress", "browse")),
        ToolDefinition("file_type_detector", "File Type Detector", "Identify true file type from binary header bytes, not extension", ToolCategory.FILES, ToolWorkspace.FILES, "detector", listOf("magic bytes", "mime")),
        ToolDefinition("checksum_verifier", "File Checksum Verifier", "Verify file integrity against expected MD5 / SHA-256 / SHA-512", ToolCategory.FILES, ToolWorkspace.FILES, "checksum", listOf("verify", "sha256", "integrity")),
        ToolDefinition("file_size_converter", "File Size & Transfer Calc", "Convert KB/MB/GB/TiB & estimate download/upload times", ToolCategory.FILES, ToolWorkspace.FILES, "size_calc", listOf("bandwidth", "mbps", "gb")),

        // ==================== 09. UTILITIES (All 91 JellyKit Utilities) ====================
        // Featured & Popular
        ToolDefinition("scientific_calc", "Scientific Calculator Pro", "Full scientific calculator: trig, logs, powers, roots, factorials, nCr, memory & history", ToolCategory.UTILITIES, ToolWorkspace.UTILITIES, "calculator", listOf("math", "trig", "log", "sin", "cos", "ncr"), featured = true),
        ToolDefinition("unit_converter", "Unit Converter", "Length, mass, temperature, data, speed, area, volume & time", ToolCategory.UTILITIES, ToolWorkspace.UTILITIES, "unit_length", listOf("metric", "imperial", "convert"), featured = true, quickAction = true),
        ToolDefinition("compound_interest", "Compound Interest", "Growth with contributions, year by year", ToolCategory.UTILITIES, ToolWorkspace.UTILITIES, "compound", listOf("finance", "savings", "apr", "invest"), featured = true),
        ToolDefinition("util_timestamp_converter", "Timestamp Converter", "Unix time, ISO 8601 and time zones", ToolCategory.UTILITIES, ToolWorkspace.UTILITIES, "timestamp", listOf("epoch", "iso", "unix", "timezone")),
        ToolDefinition("qr_generator", "QR Code Generator", "Links, text, Wi-Fi, contacts and more, PNG or SVG", ToolCategory.UTILITIES, ToolWorkspace.UTILITIES, "qr", listOf("barcode", "wifi", "scan", "svg"), topRank = 15),

        // Core Converters
        ToolDefinition("length_converter", "Length Converter", "Convert length units instantly", ToolCategory.UTILITIES, ToolWorkspace.UTILITIES, "unit_length", listOf("cm", "inch", "ft", "km", "mile")),
        ToolDefinition("weight_converter", "Weight Converter", "Convert weight units instantly", ToolCategory.UTILITIES, ToolWorkspace.UTILITIES, "unit_weight", listOf("kg", "lb", "gram", "ounce")),
        ToolDefinition("temp_converter", "Temperature Converter", "Convert temperature units instantly", ToolCategory.UTILITIES, ToolWorkspace.UTILITIES, "unit_temp", listOf("celsius", "fahrenheit", "kelvin")),
        ToolDefinition("speed_converter", "Speed Converter", "Convert speed units instantly", ToolCategory.UTILITIES, ToolWorkspace.UTILITIES, "unit_speed", listOf("mph", "kmh", "knots")),
        ToolDefinition("area_converter", "Area Converter", "Convert area units instantly", ToolCategory.UTILITIES, ToolWorkspace.UTILITIES, "unit_area", listOf("acre", "hectare", "sqft")),
        ToolDefinition("volume_converter", "Volume Converter", "Convert volume units instantly", ToolCategory.UTILITIES, ToolWorkspace.UTILITIES, "unit_volume", listOf("liter", "gallon", "cup")),
        ToolDefinition("data_converter", "Bytes Converter", "Convert bytes units instantly (B, KB, MB, GB, TB, KiB, MiB, GiB)", ToolCategory.UTILITIES, ToolWorkspace.UTILITIES, "unit_data", listOf("mb", "gb", "tb", "bytes")),

        // Percentages, Ratios & Everyday Money
        ToolDefinition("percentage_tip", "Percentage Calculator", "Percent of, what percent, change and difference", ToolCategory.UTILITIES, ToolWorkspace.UTILITIES, "percentage", listOf("percent", "ratio", "difference")),
        ToolDefinition("util_percentage_change", "Percentage Change", "Increase or decrease between two values", ToolCategory.UTILITIES, ToolWorkspace.UTILITIES, "pct_change", listOf("increase", "decrease", "growth")),
        ToolDefinition("util_ratio_calculator", "Ratio Calculator", "Simplify ratios and solve a : b = c : x", ToolCategory.UTILITIES, ToolWorkspace.UTILITIES, "ratio", listOf("simplify", "proportion", "aspect")),
        ToolDefinition("util_proportion_calculator", "Proportion Calculator", "Solve a : b = c : x and simplify ratios", ToolCategory.UTILITIES, ToolWorkspace.UTILITIES, "proportion", listOf("ratio", "cross multiply", "solve")),
        ToolDefinition("util_discount_calculator", "Discount Calculator", "Sale price, savings and stacked discounts", ToolCategory.UTILITIES, ToolWorkspace.UTILITIES, "discount", listOf("sale", "coupon", "savings")),
        ToolDefinition("util_tip_calculator", "Tip Calculator", "Tip and split the bill", ToolCategory.UTILITIES, ToolWorkspace.UTILITIES, "tip", listOf("gratuity", "restaurant", "bill")),
        ToolDefinition("util_split_bill", "Split Bill Calculator", "Split a bill and tip between people", ToolCategory.UTILITIES, ToolWorkspace.UTILITIES, "split_bill", listOf("group", "tip", "per person")),
        ToolDefinition("util_unit_price", "Unit Price Comparison", "Which pack is better value per gram, ml or piece", ToolCategory.UTILITIES, ToolWorkspace.UTILITIES, "unit_price", listOf("grocery", "per gram", "deal", "compare")),
        ToolDefinition("util_vat_gst_tax", "VAT / GST / Sales Tax", "Add or remove tax from a price", ToolCategory.UTILITIES, ToolWorkspace.UTILITIES, "vat_tax", listOf("tax", "vat", "gst", "sales")),

        // Finance & Investing
        ToolDefinition("util_cagr_calculator", "CAGR Calculator", "Compound annual growth rate between two values", ToolCategory.UTILITIES, ToolWorkspace.UTILITIES, "cagr", listOf("annualized", "growth", "invest")),
        ToolDefinition("loan_calculator", "Loan Calculator", "Monthly payment, total interest and amortization", ToolCategory.UTILITIES, ToolWorkspace.UTILITIES, "loan", listOf("emi", "interest", "amortization")),
        ToolDefinition("util_emi_calculator", "EMI Calculator", "Equated monthly installment for any loan", ToolCategory.UTILITIES, ToolWorkspace.UTILITIES, "emi", listOf("loan", "monthly", "installment")),
        ToolDefinition("util_mortgage_calculator", "Mortgage Calculator", "Monthly payment, total interest and amortization", ToolCategory.UTILITIES, ToolWorkspace.UTILITIES, "mortgage", listOf("home loan", "down payment", "house")),
        ToolDefinition("util_simple_interest", "Simple Interest", "Interest on a principal without compounding", ToolCategory.UTILITIES, ToolWorkspace.UTILITIES, "simple_interest", listOf("principal", "rate", "interest")),
        ToolDefinition("util_sip_calculator", "SIP Calculator", "Future value of a monthly investment plan", ToolCategory.UTILITIES, ToolWorkspace.UTILITIES, "sip", listOf("mutual fund", "monthly", "invest")),
        ToolDefinition("util_inflation_calculator", "Inflation Calculator", "Future cost and purchasing power over time", ToolCategory.UTILITIES, ToolWorkspace.UTILITIES, "inflation", listOf("cpi", "purchasing power", "future cost")),
        ToolDefinition("util_savings_goal", "Savings Goal Calculator", "How long until you reach a savings target", ToolCategory.UTILITIES, ToolWorkspace.UTILITIES, "savings_goal", listOf("target", "save", "months")),
        ToolDefinition("util_rule_of_72", "Rule of 72", "Years for an investment to double", ToolCategory.UTILITIES, ToolWorkspace.UTILITIES, "rule_of_72", listOf("double", "compound", "rate")),
        ToolDefinition("util_hourly_salary", "Hourly ↔ Annual Salary", "Convert between hourly, weekly, monthly and yearly pay", ToolCategory.UTILITIES, ToolWorkspace.UTILITIES, "util_salary", listOf("wage", "pay", "salary", "hourly")),
        ToolDefinition("util_roi_calculator", "ROI Calculator", "Return on investment, with annualized return", ToolCategory.UTILITIES, ToolWorkspace.UTILITIES, "util_roi", listOf("return", "investment", "profit")),
        ToolDefinition("util_freelance_rate", "Freelance Rate Calculator", "Hourly and day rate from your income goal, costs and tax", ToolCategory.UTILITIES, ToolWorkspace.UTILITIES, "freelance_rate", listOf("consulting", "day rate", "contractor")),

        // Math, Algebra & Statistics
        ToolDefinition("util_scientific_basic", "Scientific Calculator", "Trigonometry, logs, powers, factorials and history", ToolCategory.UTILITIES, ToolWorkspace.UTILITIES, "calculator", listOf("math", "trig", "calculator")),
        ToolDefinition("util_average_calculator", "Average Calculator", "Mean, sum and count of a list of numbers", ToolCategory.UTILITIES, ToolWorkspace.UTILITIES, "average", listOf("mean", "sum", "count")),
        ToolDefinition("util_weighted_average", "Weighted Average", "Average where each value has a weight", ToolCategory.UTILITIES, ToolWorkspace.UTILITIES, "weighted_avg", listOf("gpa", "grade", "weight")),
        ToolDefinition("util_prime_checker", "Prime Number Checker", "Is it prime? Prime factorization and the next prime", ToolCategory.UTILITIES, ToolWorkspace.UTILITIES, "prime", listOf("factors", "primality", "math")),
        ToolDefinition("util_gcd_lcm", "GCD & LCM Calculator", "Greatest common divisor and least common multiple", ToolCategory.UTILITIES, ToolWorkspace.UTILITIES, "gcd_lcm", listOf("divisor", "multiple", "math")),
        ToolDefinition("util_factorial", "Factorial Calculator", "Exact n! for large numbers", ToolCategory.UTILITIES, ToolWorkspace.UTILITIES, "factorial", listOf("n!", "bigint", "combinatorics")),
        ToolDefinition("util_exponent_root", "Exponent & Root Calculator", "Powers and nth roots", ToolCategory.UTILITIES, ToolWorkspace.UTILITIES, "exponent_root", listOf("power", "sqrt", "cube root")),
        ToolDefinition("util_logarithm", "Logarithm Calculator", "log in any base, ln and log₂", ToolCategory.UTILITIES, ToolWorkspace.UTILITIES, "logarithm", listOf("ln", "log2", "log10")),
        ToolDefinition("util_modulo", "Modulo Calculator", "Modulo vs. remainder, and the integer quotient", ToolCategory.UTILITIES, ToolWorkspace.UTILITIES, "modulo", listOf("mod", "remainder", "quotient")),
        ToolDefinition("util_quadratic", "Quadratic Equation Solver", "Real and complex roots of ax² + bx + c", ToolCategory.UTILITIES, ToolWorkspace.UTILITIES, "quadratic", listOf("roots", "parabola", "algebra")),
        ToolDefinition("util_fraction", "Fraction Calculator", "Add, subtract, multiply and divide fractions", ToolCategory.UTILITIES, ToolWorkspace.UTILITIES, "fraction", listOf("numerator", "denominator", "mixed")),
        ToolDefinition("util_statistics", "Statistics Calculator", "Mean, median, mode, standard deviation, percentiles and outliers", ToolCategory.UTILITIES, ToolWorkspace.UTILITIES, "statistics", listOf("median", "stdev", "iqr", "percentiles")),

        // Dates, Time, Clocks & Timers
        ToolDefinition("util_unix_timestamp", "Unix Timestamp", "Current epoch time and conversions", ToolCategory.UTILITIES, ToolWorkspace.UTILITIES, "unix_timestamp", listOf("epoch", "seconds", "millis")),
        ToolDefinition("util_time_calculator", "Time Calculator", "Add and subtract hours, minutes and seconds", ToolCategory.UTILITIES, ToolWorkspace.UTILITIES, "time_calc", listOf("hours", "minutes", "seconds")),
        ToolDefinition("date_age_calc", "Date Difference", "Days, weeks and business days between dates", ToolCategory.UTILITIES, ToolWorkspace.UTILITIES, "date_diff", listOf("calendar", "days", "between")),
        ToolDefinition("util_timezone_converter", "Time Zone Converter", "Compare a moment across time zones", ToolCategory.UTILITIES, ToolWorkspace.UTILITIES, "timezone", listOf("utc", "est", "pst", "ist")),
        ToolDefinition("util_world_clock", "World Clock", "Current time across cities and time zones", ToolCategory.UTILITIES, ToolWorkspace.UTILITIES, "world_clock", listOf("cities", "time", "global")),
        ToolDefinition("util_week_number", "Week Number", "ISO week number, day of year and week date ranges", ToolCategory.UTILITIES, ToolWorkspace.UTILITIES, "week_number", listOf("iso week", "calendar", "quarter")),
        ToolDefinition("util_iso8601_formatter", "ISO 8601 Formatter", "A date in ISO 8601, RFC 2822, Unix and more", ToolCategory.UTILITIES, ToolWorkspace.UTILITIES, "iso8601", listOf("rfc2822", "format", "date")),
        ToolDefinition("util_relative_time", "Relative Time", "\"3 days ago\" or \"in 2 hours\" for any date", ToolCategory.UTILITIES, ToolWorkspace.UTILITIES, "relative_time", listOf("ago", "humanize", "time")),
        ToolDefinition("util_countdown_date", "Countdown", "Live countdown to (or time since) any date", ToolCategory.UTILITIES, ToolWorkspace.UTILITIES, "date_countdown", listOf("event", "days left", "since")),
        ToolDefinition("util_duration_calculator", "Duration Calculator", "Add durations like 1h 30m + 2:20:00, convert to ISO 8601", ToolCategory.UTILITIES, ToolWorkspace.UTILITIES, "duration_calc", listOf("iso8601", "pt", "sum time")),
        ToolDefinition("util_working_days", "Working Days Calculator", "Business days between dates, skipping weekends and holidays", ToolCategory.UTILITIES, ToolWorkspace.UTILITIES, "working_days", listOf("business days", "weekends", "holidays")),
        ToolDefinition("util_add_days", "Add / Subtract Days", "The date N days before or after another", ToolCategory.UTILITIES, ToolWorkspace.UTILITIES, "add_days", listOf("plus days", "minus days", "calendar")),
        ToolDefinition("util_age_calculator", "Age Calculator", "Exact age in years, months and days, and the next birthday", ToolCategory.UTILITIES, ToolWorkspace.UTILITIES, "age_calc", listOf("birthday", "years", "dob")),
        ToolDefinition("util_stopwatch", "Stopwatch", "Precise stopwatch with lap times", ToolCategory.UTILITIES, ToolWorkspace.UTILITIES, "stopwatch", listOf("laps", "chronometer", "milliseconds")),
        ToolDefinition("util_countdown_timer", "Countdown Timer", "Minutes-and-seconds timer with an alarm", ToolCategory.UTILITIES, ToolWorkspace.UTILITIES, "countdown_timer", listOf("alarm", "kitchen timer", "minutes")),
        ToolDefinition("pomodoro_timer", "Pomodoro Timer", "Focus and break rounds (25/5/15) with sound", ToolCategory.UTILITIES, ToolWorkspace.UTILITIES, "timer", listOf("focus", "25/5", "study")),

        // QR Codes & Barcodes
        ToolDefinition("util_wifi_qr", "Wi-Fi QR Code", "Let guests join your Wi-Fi by scanning", ToolCategory.UTILITIES, ToolWorkspace.UTILITIES, "wifi_qr", listOf("ssid", "wpa", "network", "qr")),
        ToolDefinition("util_vcard_qr", "Contact QR Code (vCard)", "A scannable business card", ToolCategory.UTILITIES, ToolWorkspace.UTILITIES, "vcard_qr", listOf("contact", "business card", "qr")),
        ToolDefinition("util_qr_scanner", "QR Code Scanner", "Read QR codes from images or screenshots locally", ToolCategory.UTILITIES, ToolWorkspace.UTILITIES, "qr_scanner", listOf("scan", "decode", "image", "barcode")),
        ToolDefinition("util_barcode_generator", "Barcode Generator", "Code 128, EAN-13, UPC-A, EAN-8 and Code 39", ToolCategory.UTILITIES, ToolWorkspace.UTILITIES, "barcode", listOf("code128", "code39", "ean", "upc")),
        ToolDefinition("util_ean13_barcode", "EAN-13 Barcode", "Retail product barcodes with automatic check digit", ToolCategory.UTILITIES, ToolWorkspace.UTILITIES, "ean13", listOf("retail", "gtin", "check digit")),
        ToolDefinition("util_upca_barcode", "UPC-A Barcode", "US/Canada retail barcodes with automatic check digit", ToolCategory.UTILITIES, ToolWorkspace.UTILITIES, "upca", listOf("upc", "retail", "barcode")),

        // Random, Numbers & Words
        ToolDefinition("util_random_number", "Random Number Generator", "Secure random numbers in any range, unique or sorted", ToolCategory.UTILITIES, ToolWorkspace.UTILITIES, "random_number", listOf("rng", "csprng", "range")),
        ToolDefinition("util_random_color", "Random Color Generator", "Random colors with HEX, RGB and HSL", ToolCategory.UTILITIES, ToolWorkspace.UTILITIES, "random_color", listOf("hex", "rgb", "hsl", "swatch")),
        ToolDefinition("util_random_name", "Random Name Generator", "Made-up names and usernames for testing", ToolCategory.UTILITIES, ToolWorkspace.UTILITIES, "random_name", listOf("fake", "test data", "names")),
        ToolDefinition("random_picker", "Random Picker", "Pick winners or shuffle a list fairly", ToolCategory.UTILITIES, ToolWorkspace.UTILITIES, "random_picker", listOf("winner", "shuffle", "raffle")),
        ToolDefinition("util_dice_coin", "Dice Roller & Coin Flip", "Roll any dice (d4–d100) or flip a coin", ToolCategory.UTILITIES, ToolWorkspace.UTILITIES, "dice_coin", listOf("d20", "d6", "coin", "roll")),
        ToolDefinition("util_number_base", "Number Base Converter", "Binary, octal, decimal, hex and any base 2–36, any size", ToolCategory.UTILITIES, ToolWorkspace.UTILITIES, "util_number_base", listOf("binary", "hex", "radix", "base36")),
        ToolDefinition("util_roman_numerals", "Roman Numeral Converter", "Numbers to Roman numerals and back (1–3999)", ToolCategory.UTILITIES, ToolWorkspace.UTILITIES, "roman", listOf("roman", "xl", "mmxxvi")),
        ToolDefinition("util_number_to_words", "Number to Words", "Write any number out in English words", ToolCategory.UTILITIES, ToolWorkspace.UTILITIES, "number_words", listOf("spell", "english", "words")),
        ToolDefinition("util_amount_in_words", "Amount in Words (Cheque Writer)", "Money amounts written out for cheques and invoices", ToolCategory.UTILITIES, ToolWorkspace.UTILITIES, "cheque_words", listOf("cheque", "check", "currency", "words")),

        // Health, Travel, Print, CSS Layout & Audio
        ToolDefinition("bmi_bmr_calc", "BMI Calculator", "Body mass index and the healthy weight range for your height", ToolCategory.UTILITIES, ToolWorkspace.UTILITIES, "bmi", listOf("health", "weight", "height")),
        ToolDefinition("util_calorie_tdee", "Calorie Calculator (TDEE)", "Daily calories to maintain, lose or gain weight", ToolCategory.UTILITIES, ToolWorkspace.UTILITIES, "tdee", listOf("bmr", "calories", "macros", "diet")),
        ToolDefinition("util_fuel_cost", "Fuel Cost Calculator", "Trip fuel cost from distance, economy and price", ToolCategory.UTILITIES, ToolWorkspace.UTILITIES, "fuel_cost", listOf("gas", "mpg", "trip", "mileage")),
        ToolDefinition("util_electricity_cost", "Electricity Cost Calculator", "Running cost of a device per day, month and year", ToolCategory.UTILITIES, ToolWorkspace.UTILITIES, "electricity_cost", listOf("kwh", "watts", "power", "bill")),
        ToolDefinition("util_running_pace", "Running Pace Calculator", "Pace, speed and race-time predictions", ToolCategory.UTILITIES, ToolWorkspace.UTILITIES, "running_pace", listOf("5k", "10k", "marathon", "pace")),
        ToolDefinition("aspect_ratio", "Aspect Ratio Calculator", "Calculate and scale dimensions by ratio", ToolCategory.UTILITIES, ToolWorkspace.UTILITIES, "aspect", listOf("16:9", "resolution", "dimensions")),
        ToolDefinition("util_dpi_print", "DPI & Print Size", "Pixels, inches and DPI for printing", ToolCategory.UTILITIES, ToolWorkspace.UTILITIES, "dpi_print", listOf("ppi", "print", "inches", "300dpi")),
        ToolDefinition("util_resolution_calc", "Resolution Calculator", "Megapixels, aspect ratio and pixel density", ToolCategory.UTILITIES, ToolWorkspace.UTILITIES, "resolution_calc", listOf("megapixels", "ppi", "screen")),
        ToolDefinition("util_px_rem", "px ⇄ rem / em Converter", "Pixels to rem and em (and back) for any root size", ToolCategory.UTILITIES, ToolWorkspace.UTILITIES, "px_rem", listOf("css", "rem", "em", "typography")),
        ToolDefinition("util_viewport_calc", "Viewport Unit Calculator", "vw, vh, vmin and vmax to pixels", ToolCategory.UTILITIES, ToolWorkspace.UTILITIES, "viewport_calc", listOf("vw", "vh", "vmin", "css")),
        ToolDefinition("util_grid_8px", "8px Grid Calculator", "Snap sizes to an 8-point (or any) grid", ToolCategory.UTILITIES, ToolWorkspace.UTILITIES, "grid_8px", listOf("8pt", "spacing", "design", "snap")),
        ToolDefinition("util_golden_ratio", "Golden Ratio Calculator", "Split a size by φ and build a golden type scale", ToolCategory.UTILITIES, ToolWorkspace.UTILITIES, "golden_ratio", listOf("phi", "1.618", "type scale")),
        ToolDefinition("util_tone_generator", "Tone Generator", "Sine, square, saw and triangle tones at any frequency", ToolCategory.UTILITIES, ToolWorkspace.UTILITIES, "util_tone", listOf("hz", "sine", "frequency", "audio")),
        ToolDefinition("util_noise_generator", "White / Pink / Brown Noise", "Noise for focus, sleep or acoustic testing", ToolCategory.UTILITIES, ToolWorkspace.UTILITIES, "noise_gen", listOf("white noise", "pink noise", "sleep", "focus")),
        ToolDefinition("util_metronome", "Metronome", "Accurate clicks with accents, 30–260 BPM", ToolCategory.UTILITIES, ToolWorkspace.UTILITIES, "util_metronome", listOf("bpm", "tempo", "rhythm", "music")),

        // ==================== 10. BUSINESS ====================
        ToolDefinition("invoice_generator", "Invoice Generator", "Create branded PDF invoices with line items, tax, discount & currency", ToolCategory.BUSINESS, ToolWorkspace.BUSINESS, "invoice", listOf("billing", "pdf", "client"), featured = true, topRank = 9),
        ToolDefinition("receipt_generator", "Receipt Generator", "Generate clean printable payment receipts as PDF", ToolCategory.BUSINESS, ToolWorkspace.BUSINESS, "receipt", listOf("payment", "pos", "pdf"), featured = true, topRank = 16),
        ToolDefinition("simple_bill", "Simple Bill Generator", "Quick itemized customer bill exported as PDF", ToolCategory.BUSINESS, ToolWorkspace.BUSINESS, "bill", listOf("quote", "estimate", "pdf")),
        ToolDefinition("expense_report", "Expense Report", "Itemized reimbursement report with totals exported as PDF", ToolCategory.BUSINESS, ToolWorkspace.BUSINESS, "expense", listOf("reimbursement", "accounting")),
        ToolDefinition("packing_slip", "Packing Slip Generator", "Shipment contents list without prices exported as PDF", ToolCategory.BUSINESS, ToolWorkspace.BUSINESS, "packing", listOf("shipping", "warehouse")),
        ToolDefinition("profit_margin", "Profit Margin & Markup", "Compute gross margin %, markup % & net profit from cost/price", ToolCategory.BUSINESS, ToolWorkspace.BUSINESS, "margin", listOf("markup", "pricing", "profit")),
        ToolDefinition("break_even", "Break-Even Calculator", "Find exact units and revenue required to cover fixed costs", ToolCategory.BUSINESS, ToolWorkspace.BUSINESS, "breakeven", listOf("fixed cost", "units")),
        ToolDefinition("roi_calculator", "ROI & CAGR Calculator", "Calculate Return on Investment and annualized growth rate", ToolCategory.BUSINESS, ToolWorkspace.BUSINESS, "roi", listOf("return", "cagr", "growth")),
        ToolDefinition("sales_tax_vat", "Sales Tax & VAT Calculator", "Add or extract sales tax / GST / VAT from any amount", ToolCategory.BUSINESS, ToolWorkspace.BUSINESS, "tax", listOf("gst", "vat", "sales tax")),
        ToolDefinition("salary_hourly", "Salary ⇄ Hourly Converter", "Convert hourly rate to annual, monthly, biweekly & daily pay", ToolCategory.BUSINESS, ToolWorkspace.BUSINESS, "salary", listOf("wage", "paycheck", "freelance")),
        ToolDefinition("payment_fees", "Stripe & PayPal Fee Calc", "Calculate gateway fees and exact invoice amount to receive target net", ToolCategory.BUSINESS, ToolWorkspace.BUSINESS, "fees", listOf("stripe", "paypal", "processing")),

        // ==================== 11. SOCIAL ====================
        ToolDefinition("social_image_maker", "Social Image Maker", "Create branded social cards with photo/gradient, headline & safe zones", ToolCategory.SOCIAL, ToolWorkspace.SOCIAL, "maker", listOf("post", "card", "banner"), featured = true, topRank = 11),
        ToolDefinition("social_char_counter", "Social Character Counter", "Live limit bars for X, Instagram, LinkedIn, TikTok, YouTube, SEO & SMS", ToolCategory.SOCIAL, ToolWorkspace.SOCIAL, "counter", listOf("twitter", "instagram", "limits"), featured = true),
        ToolDefinition("caption_formatter", "Caption & Line Break Formatter", "Preserve blank lines & tidy hashtags for Instagram & LinkedIn", ToolCategory.SOCIAL, ToolWorkspace.SOCIAL, "caption", listOf("instagram", "hashtags", "breaks"), featured = true),
        ToolDefinition("ig_post_resizer", "Instagram Post (1080×1080)", "Resize & fit photos for square Instagram posts", ToolCategory.SOCIAL, ToolWorkspace.IMAGE, "social_ig_post", listOf("instagram", "square")),
        ToolDefinition("ig_story_resizer", "Instagram Story (1080×1920)", "Format photos for Stories & Reels covers with safe zones", ToolCategory.SOCIAL, ToolWorkspace.IMAGE, "social_ig_story", listOf("reels", "tiktok", "9:16")),
        ToolDefinition("x_post_resizer", "X / Twitter Post (1600×900)", "16:9 in-feed images that never get cropped", ToolCategory.SOCIAL, ToolWorkspace.IMAGE, "social_x_post", listOf("twitter", "16:9")),
        ToolDefinition("x_header_resizer", "X / Twitter Header (1500×500)", "Profile banner sized cleanly for X", ToolCategory.SOCIAL, ToolWorkspace.IMAGE, "social_x_header", listOf("banner", "profile")),
        ToolDefinition("linkedin_post_resizer", "LinkedIn Post (1200×627)", "Crisp feed images and article covers for LinkedIn", ToolCategory.SOCIAL, ToolWorkspace.IMAGE, "social_li_post", listOf("linkedin", "article")),
        ToolDefinition("yt_thumbnail_resizer", "YouTube Thumbnail (1280×720)", "HD 16:9 YouTube thumbnails with bold headline overlay", ToolCategory.SOCIAL, ToolWorkspace.SOCIAL, "yt_thumb", listOf("youtube", "thumbnail")),
        ToolDefinition("og_image_maker", "Open Graph Image (1200×630)", "Generate link-preview OG images for websites & blogs", ToolCategory.SOCIAL, ToolWorkspace.SOCIAL, "og_image", listOf("meta", "seo", "preview")),
        ToolDefinition("profile_pic_maker", "Profile Picture Maker", "Create crisp circular/square avatars with gradient rings", ToolCategory.SOCIAL, ToolWorkspace.IMAGE, "avatar", listOf("pfp", "avatar", "circle")),
        ToolDefinition("utm_builder", "UTM Campaign Link Builder", "Build clean tracked campaign URLs with UTM parameters", ToolCategory.SOCIAL, ToolWorkspace.SOCIAL, "utm", listOf("analytics", "marketing", "url")),

        // ==================== 12. SECURITY ====================
        ToolDefinition("password_generator", "Password Generator", "Generate secure passwords, passphrases & usernames locally", ToolCategory.SECURITY, ToolWorkspace.SECURITY, "password", listOf("strong", "passphrase", "username", "random"), featured = true, topRank = 8, quickAction = true),
        ToolDefinition("password_strength", "Password Strength & Entropy", "Measure bit entropy, crack time & pattern vulnerabilities locally", ToolCategory.SECURITY, ToolWorkspace.SECURITY, "strength", listOf("entropy", "audit", "crack")),
        ToolDefinition("aes_encrypt", "AES-256-GCM Encrypt / Decrypt", "Authenticated PBKDF2 + AES-256-GCM text encryption on-device", ToolCategory.SECURITY, ToolWorkspace.SECURITY, "aes", listOf("cipher", "vault", "secret"), featured = true),
        ToolDefinition("hmac_signer", "HMAC Signature Generator", "Sign payloads with HMAC-SHA256 / SHA-384 / SHA-512", ToolCategory.SECURITY, ToolWorkspace.SECURITY, "hmac", listOf("webhook", "signature")),
        ToolDefinition("sri_hash", "SRI Integrity Hash Generator", "Generate SHA-256/384/512 Subresource Integrity attributes", ToolCategory.SECURITY, ToolWorkspace.SECURITY, "sri", listOf("csp", "script", "integrity")),
        ToolDefinition("api_key_gen", "API Key & Secret Generator", "Generate hex, Base64URL & prefixed tokens (sk_live_...)", ToolCategory.SECURITY, ToolWorkspace.SECURITY, "apikey", listOf("token", "secret", "bearer")),
        ToolDefinition("pii_redactor", "PII & Secret Redactor", "Automatically mask emails, phones, cards, SSNs & API keys in text", ToolCategory.SECURITY, ToolWorkspace.SECURITY, "redact", listOf("privacy", "mask", "sanitize", "gdpr")),

        // ==================== 13. MEDIA ====================
        ToolDefinition("audio_inspector", "Audio Inspector & Waveform", "Inspect codec, duration, sample rate, tags & visualize waveform", ToolCategory.MEDIA, ToolWorkspace.MEDIA, "audio_inspect", listOf("mp3", "wav", "waveform", "tags"), featured = true),
        ToolDefinition("video_frame_extractor", "Video Inspector & Frame Grab", "Inspect video specs & extract high-res PNG frames at any timestamp", ToolCategory.MEDIA, ToolWorkspace.MEDIA, "video_frames", listOf("mp4", "screenshot", "frame", "thumbnail"), featured = true),
        ToolDefinition("tone_generator", "Tone & Frequency Generator", "Real-time audio synthesizer: Sine, Square, Triangle & Sawtooth", ToolCategory.MEDIA, ToolWorkspace.MEDIA, "tone", listOf("hz", "sine", "frequency", "speaker")),
        ToolDefinition("metronome_bpm", "Metronome & BPM Tapper", "Interactive tap-tempo BPM detector and steady audio click metronome", ToolCategory.MEDIA, ToolWorkspace.MEDIA, "bpm", listOf("tempo", "music", "rhythm")),
        ToolDefinition("subtitle_converter", "Subtitle Editor (SRT ⇄ VTT)", "Convert SRT ↔ WebVTT and shift subtitle timestamps by milliseconds", ToolCategory.MEDIA, ToolWorkspace.MEDIA, "subtitles", listOf("srt", "vtt", "captions", "sync")),
        ToolDefinition("bitrate_calc", "Media Bitrate & Size Calc", "Estimate audio/video file size from duration and bitrate", ToolCategory.MEDIA, ToolWorkspace.MEDIA, "bitrate", listOf("mbps", "kbps", "video size"))
    )

    val byId: Map<String, ToolDefinition> = allTools.associateBy { it.id }

    fun byCategory(category: ToolCategory): List<ToolDefinition> =
        allTools.filter { it.category == category }

    fun countByCategory(category: ToolCategory): Int =
        allTools.count { it.category == category }

    val quickActions: List<ToolDefinition> = allTools.filter { it.quickAction }

    val top20: List<ToolDefinition> = allTools
        .filter { it.topRank != null }
        .sortedBy { it.topRank }

    val commonTasks: List<ToolDefinition> = allTools.filter { it.commonTask }

    fun search(query: String, category: ToolCategory? = null): List<ToolDefinition> {
        val base = if (category == null) allTools else byCategory(category)
        val q = query.trim().lowercase()
        if (q.isEmpty()) return base
        val tokens = q.split(Regex("\\s+")).filter { it.isNotBlank() }
        return base
            .mapNotNull { tool ->
                val haystack = buildString {
                    append(tool.name.lowercase()).append(' ')
                    append(tool.description.lowercase()).append(' ')
                    append(tool.category.title.lowercase()).append(' ')
                    append(tool.keywords.joinToString(" ").lowercase())
                }
                val allMatch = tokens.all { haystack.contains(it) }
                if (!allMatch) return@mapNotNull null
                val score = when {
                    tool.name.lowercase() == q -> 100
                    tool.name.lowercase().startsWith(q) -> 80
                    tool.name.lowercase().contains(q) -> 60
                    tool.keywords.any { it.lowercase().contains(q) } -> 40
                    else -> 20
                }
                tool to score
            }
            .sortedByDescending { it.second }
            .map { it.first }
    }

    /**
     * Powers OmniKit's signature "Drop anything — We'll figure out what it is."
     */
    fun suggestForInput(
        mimeType: String,
        fileName: String,
        textSample: String? = null
    ): Pair<String, List<ToolDefinition>> {
        val ext = fileName.substringAfterLast('.', "").lowercase()
        val mime = mimeType.lowercase()

        if (mime.startsWith("image/") || ext in setOf("jpg", "jpeg", "png", "webp", "bmp", "gif", "heic")) {
            return "Image (${ext.uppercase().ifEmpty { "PHOTO" }})" to listOfNotNull(
                byId["photo_editor"],
                byId["image_compressor"],
                byId["image_converter"],
                byId["screenshot_studio"],
                byId["image_resizer"],
                byId["remove_metadata"],
                byId["image_metadata"],
                byId["images_to_pdf"],
                byId["file_inspector"]
            )
        }

        if (mime == "application/pdf" || ext == "pdf") {
            return "PDF Document" to listOfNotNull(
                byId["pdf_studio"],
                byId["pdf_viewer"],
                byId["compress_pdf"],
                byId["sign_pdf"],
                byId["split_pdf"],
                byId["merge_pdf"],
                byId["pdf_to_images"],
                byId["pdf_to_text"],
                byId["watermark_pdf"],
                byId["protect_pdf"]
            )
        }

        if (mime == "application/zip" || ext == "zip") {
            return "ZIP Archive" to listOfNotNull(
                byId["zip_extractor"],
                byId["file_inspector"],
                byId["checksum_verifier"]
            )
        }

        if (mime.startsWith("audio/") || ext in setOf("mp3", "wav", "m4a", "aac", "ogg", "flac")) {
            return "Audio File" to listOfNotNull(
                byId["audio_inspector"],
                byId["bitrate_calc"],
                byId["file_inspector"]
            )
        }

        if (mime.startsWith("video/") || ext in setOf("mp4", "mkv", "mov", "webm", "avi")) {
            return "Video File" to listOfNotNull(
                byId["video_frame_extractor"],
                byId["bitrate_calc"],
                byId["file_inspector"]
            )
        }

        if (ext == "csv" || ext == "tsv" || mime.contains("csv")) {
            return "CSV Spreadsheet" to listOfNotNull(
                byId["csv_studio"],
                byId["csv_analyzer"],
                byId["csv_charts"],
                byId["csv_cleaner"],
                byId["csv_to_json"],
                byId["csv_to_sql"]
            )
        }

        if (ext == "json" || mime.contains("json")) {
            return "JSON Data" to listOfNotNull(
                byId["json_studio"],
                byId["json_to_csv"],
                byId["yaml_json"],
                byId["json_flatten"],
                byId["diff_checker"]
            )
        }

        if (ext in setOf("srt", "vtt")) {
            return "Subtitle File (${ext.uppercase()})" to listOfNotNull(
                byId["subtitle_converter"],
                byId["text_cleaner"],
                byId["find_replace"]
            )
        }

        if (ext in setOf("md", "markdown")) {
            return "Markdown Document" to listOfNotNull(
                byId["markdown_editor"],
                byId["text_analyzer"],
                byId["text_cleaner"]
            )
        }

        // Smart content sniffing for pasted clipboard text!
        val sample = textSample?.trim().orEmpty()
        if (sample.isNotEmpty()) {
            if (sample.matches(Regex("^[A-Za-z0-9_-]+\\.[A-Za-z0-9_-]+\\.[A-Za-z0-9_-]+$"))) {
                return "JWT Token" to listOfNotNull(byId["jwt_decoder"], byId["base64_codec"], byId["hash_generator"])
            }
            if ((sample.startsWith("{") && sample.endsWith("}")) || (sample.startsWith("[") && sample.endsWith("]"))) {
                return "JSON Snippet" to listOfNotNull(byId["json_studio"], byId["json_to_csv"], byId["yaml_json"], byId["json_flatten"])
            }
            if (sample.matches(Regex("^#([A-Fa-f0-9]{6}|[A-Fa-f0-9]{3}|[A-Fa-f0-9]{8})$"))) {
                return "Hex Color ($sample)" to listOfNotNull(byId["color_picker"], byId["palette_generator"], byId["contrast_checker"])
            }
            if (sample.startsWith("http://") || sample.startsWith("https://")) {
                return "URL Link" to listOfNotNull(byId["qr_generator"], byId["url_codec"], byId["utm_builder"])
            }
            if (sample.lines().size >= 2 && sample.lines().first().count { it == ',' } >= 2) {
                return "CSV Text" to listOfNotNull(byId["csv_studio"], byId["csv_analyzer"], byId["csv_charts"], byId["csv_to_json"])
            }
            if (sample.contains("-->") && sample.contains(":")) {
                return "Subtitle Text (SRT/VTT)" to listOfNotNull(byId["subtitle_converter"], byId["text_cleaner"])
            }
            return "Text / Code" to listOfNotNull(
                byId["text_analyzer"],
                byId["markdown_editor"],
                byId["text_cleaner"],
                byId["regex_tester"],
                byId["base64_codec"],
                byId["hash_generator"],
                byId["social_char_counter"],
                byId["pii_redactor"]
            )
        }

        return "Any File" to listOfNotNull(
            byId["file_inspector"],
            byId["file_type_detector"],
            byId["checksum_verifier"],
            byId["zip_creator"]
        )
    }
}
