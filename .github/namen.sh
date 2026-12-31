#!/usr/bin/env bash
# Listet Namen und Aufrufe der Klassen auf, an denen der Adapter hängt. Hilft beim Anpassen an ein neues Minecraft.
cp="$(cat pfad.txt)"
jars=$(tr ':' '\n' <<< "$cp" | grep -iE 'minecraft|fabric-' )
for j in $jars; do unzip -Z1 "$j" 2>/dev/null | grep '\.class$'; done | sed 's/\.class$//; s#/#.#g' | sort -u > alle.txt
muster='(GameRenderer|Camera|LightTexture|Lightmap|LightmapRenderStateExtractor|Gui|Hud|OverlayTexture|LevelRenderer|ShapeRenderer|FogRenderer|FogData|FogParameters|ParticleEngine|ItemEntityRenderer|EntityRenderer|EntityRenderState|LivingEntityRenderer|PlayerRenderer|AvatarRenderer|AvatarRenderState|PlayerRenderState|MouseHandler|KeyMapping|InputConstants|ClientLevel|ClientLevel.ClientLevelData|ItemEntity|ItemEntityRenderState|ChatComponent|OptionInstance|GuiGraphics|GuiGraphicsExtractor|RenderLayer|SubmitNodeCollector|OrderedSubmitNodeCollector|ModelPart|RenderType|RenderTypes|MobEffectInstance|DisconnectedScreen|ConnectScreen|Particle|SingleQuadParticle|SimpleSoundInstance|ItemStack|Inventory|Screen|SoundManager|DeltaTracker|HitResult|EntityHitResult|ClientReceiveMessageEvents.*|ClientSendMessageEvents.*|AttackEntityCallback|LivingEntityFeatureRendererRegistrationCallback|LivingEntityRenderLayerRegistrationCallback|HudElementRegistry|ScreenEvents.*|EntityModelSet|Font|Window|ClientPacketListener|PlayerInfo|OptionsRenderState|BlockOutlineRenderState|ClientClockManager|ClockManager|LevelTimeAccess|TextureResources|ExternalTextureProvider|EnvironmentAttributeSystem)$'
grep -E "^(net\.minecraft|com\.mojang\.blaze3d|net\.fabricmc\.fabric\.api).*[.$]$muster" alle.txt | grep -v 'net.minecraft.server' > klassen.txt
echo "=====KLASSEN"; grep -iE 'fog|lightmap|outline|clock|overlaytext|weather|gizmo' alle.txt | grep '^net.minecraft.client'
echo "=====SIGNATUREN"
xargs -a klassen.txt javap -cp "$cp" -p 2>/dev/null | grep -v 'lambda\$\|^Compiled'
javap -cp "$cp" -p net.minecraft.client.Minecraft net.minecraft.client.Options net.minecraft.world.level.Level net.minecraft.world.entity.Entity net.minecraft.world.entity.LivingEntity net.minecraft.world.entity.player.Player net.minecraft.client.player.LocalPlayer net.minecraft.client.player.AbstractClientPlayer | grep -v 'lambda\$'
echo "=====AUFRUFE"
for k in $(grep -E '\.(GameRenderer|Camera|LightTexture|Lightmap|LightmapRenderStateExtractor|Gui|Hud|OverlayTexture|LevelRenderer|FogRenderer|ItemEntityRenderer|EntityRenderer|MouseHandler|KeyMapping|ChatComponent|ParticleEngine|LivingEntityRenderer|AvatarRenderer|PlayerRenderer)$' klassen.txt); do
	echo "== $k"
	javap -cp "$cp" -p -c "$k" 2>/dev/null | grep -E '^  [a-z].*\(|invoke|ldc|putfield|bipush|sipush' | sed -E 's/^ +[0-9]+: (invoke)?/  /; s/#[0-9]+(, +[0-9]+)?//; s/ +/ /g'
done
