package fr.chatmort.airain;

import com.simibubi.create.AllPartialModels;
import com.simibubi.create.content.kinetics.base.SingleAxisRotatingVisual;

import dev.engine_room.flywheel.lib.visualization.SimpleBlockEntityVisualizer;
import fr.chatmort.airain.banc.BancEntretienRenderer;
import fr.chatmort.airain.enchant.DesenchanteurRenderer;
import fr.chatmort.airain.enchant.TableEmpireScreen;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

@Mod(value = AirainMod.ID, dist = Dist.CLIENT)
public class AirainClient {
	public AirainClient(IEventBus bus, net.neoforged.fml.ModContainer conteneur) {
		AirainPartials.init();
		// 1.73.1 : réglages côté client (lumière des grands vitraux)
		conteneur.registerConfig(net.neoforged.fml.config.ModConfig.Type.CLIENT, fr.chatmort.airain.fonderie.ReglagesClient.SPEC);
		bus.addListener(this::rendus);
		bus.addListener(fr.chatmort.airain.effets.EffetsClient::fournisseurs);   // 2.0 : particules du mod
		bus.addListener(fr.chatmort.airain.fonderie.MarteauClient::extensions);   // 2.0 : marteau-pilon animé en main
		bus.addListener(fr.chatmort.airain.effets.scene.CoeurClient::extensions);   // 2.0 : les trois Cœurs en relief
		bus.addListener(fr.chatmort.airain.fonderie.CleClient::extensions);   // 2.0 : engrenage de la clé à molette
		bus.addListener(fr.chatmort.airain.fonderie.CleClient::modeles);
		// 1.79 : tampons fixes des reflets colorés
		bus.addListener(fr.chatmort.airain.enchant.RefletsClient::tampons);
		bus.addListener(this::setup);
		bus.addListener(this::ecrans);
		// 1.77 : l'eau de la fontaine prend la couleur de l'eau du biome
		bus.addListener((net.neoforged.neoforge.client.event.RegisterColorHandlersEvent.Block e) -> e.register((s, l, p, i) ->
			l != null && p != null ? net.minecraft.client.renderer.BiomeColors.getAverageWaterColor(l, p) : 0x3F76E4, fr.chatmort.airain.fonderie.Fontaine.BLOC.get()));
		bus.addListener((net.neoforged.neoforge.client.event.RegisterColorHandlersEvent.Item e) -> e.register((st, i) -> 0xFF3F76E4, fr.chatmort.airain.fonderie.Fontaine.BLOC.get()));
		// 1.70 : aperçu miniature du carton de motif dans sa bulle d'aide
		bus.addListener((net.neoforged.neoforge.client.event.RegisterClientTooltipComponentFactoriesEvent e) ->
			e.register(fr.chatmort.airain.fonderie.Motif.Apercu.class, fr.chatmort.airain.fonderie.MotifApercu::new));
		// interface HD : à chaque rechargement des ressources, le mod regarde si le pack « Airain-Interface-HD » est actif
		bus.addListener((net.neoforged.neoforge.client.event.RegisterClientReloadListenersEvent e) ->
			e.registerReloadListener((net.minecraft.server.packs.resources.ResourceManagerReloadListener) fr.chatmort.airain.gui.InterfaceHD::recharger));
		// interface HD intégrée au mod (resourcepacks/interface_hd) : pack toujours actif, au-dessus des autres, rien à installer
		bus.addListener((net.neoforged.neoforge.event.AddPackFindersEvent e) -> e.addPackFinders(
			net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(AirainMod.ID, "resourcepacks/interface_hd"),
			net.minecraft.server.packs.PackType.CLIENT_RESOURCES, net.minecraft.network.chat.Component.literal("The Airain Empire: HD interface"),
			net.minecraft.server.packs.repository.PackSource.BUILT_IN, true, net.minecraft.server.packs.repository.Pack.Position.TOP));
		// flou derrière les menus mis à 0 une fois, au premier écran titre (monde net derrière le menu pause)
		net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(fr.chatmort.airain.gui.FlouMenus::ecran);
		// 2.0 : grandes scènes des armes (Jugement), dessinées chez tous les joueurs proches
		net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(fr.chatmort.airain.effets.scene.SceneClient::tick);
		net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(fr.chatmort.airain.effets.scene.SceneClient::rendu);
		net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(fr.chatmort.airain.effets.scene.VolClient::deconnexion);
		net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(fr.chatmort.airain.effets.scene.VolClient::nom);
		net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(fr.chatmort.airain.effets.scene.SceneClient::camera);
		net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(fr.chatmort.airain.effets.scene.SceneClient::brume);
		net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(fr.chatmort.airain.effets.scene.SceneClient::champ);
		net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(fr.chatmort.airain.effets.scene.SceneClient::figer);   // le temps arrêté du rappel au trône
		// choix final, dans le vide : on regarde librement, mais on ne marche ni ne casse à l'aveugle
		net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.client.event.MovementInputUpdateEvent e) -> {
			if (fr.chatmort.airain.effets.scene.SceneClient.lache()) e.getInput().shiftKeyDown = false;   // la touche qui vient de passer un film ne fait rien d'autre
			if (!fr.chatmort.airain.effets.scene.SceneClient.ailleurs()) return;
			var i = e.getInput(); i.leftImpulse = 0; i.forwardImpulse = 0; i.up = i.down = i.left = i.right = false; i.jumping = false; if (!fr.chatmort.airain.effets.scene.SceneClient.accroupi()) i.shiftKeyDown = false;
		});
		// la caméra de cinéma : la souris ne tourne plus la tête, l'interface s'efface (sauf la discussion et les messages)
		net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.client.event.CalculatePlayerTurnEvent e) -> { if (fr.chatmort.airain.effets.scene.SceneClient.enFilm()) e.setMouseSensitivity(-1 / 3.0); });
		net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.client.event.RenderGuiLayerEvent.Pre e) -> {
			if (!fr.chatmort.airain.effets.scene.SceneClient.enFilm()) return; var n = e.getName();
			if (!n.equals(net.neoforged.neoforge.client.gui.VanillaGuiLayers.CHAT) && !n.equals(net.neoforged.neoforge.client.gui.VanillaGuiLayers.OVERLAY_MESSAGE) && !n.equals(net.neoforged.neoforge.client.gui.VanillaGuiLayers.TITLE) && !n.equals(net.neoforged.neoforge.client.gui.VanillaGuiLayers.TAB_LIST)) e.setCanceled(true);
		});
		net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.client.event.InputEvent.InteractionKeyMappingTriggered e) -> {
			if (fr.chatmort.airain.effets.scene.SceneClient.ailleurs()) { e.setSwingHand(false); e.setCanceled(true); }
		});
		net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.client.event.RenderHighlightEvent.Block e) -> { if (fr.chatmort.airain.effets.scene.SceneClient.enFilm()) e.setCanceled(true); });   // pas de contour de bloc à l'image
		net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(fr.chatmort.airain.effets.scene.SceneClient::main);
		net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(net.neoforged.bus.api.EventPriority.NORMAL, false,
			net.neoforged.neoforge.client.event.RenderLivingEvent.Pre.class, e -> fr.chatmort.airain.effets.scene.SceneClient.ecraser(e));
		net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(fr.chatmort.airain.effets.EffetsClient::auras);   // 2.0 : armes au repos
		net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(fr.chatmort.airain.pack.Infobulles::infobulle);   // 1.92 : infobulles ex-KubeJS
		net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(fr.chatmort.airain.trophee.Lave::brouillard);   // 1.71.3
		net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(fr.chatmort.airain.fonderie.ControleRendu::molette);   // 1.74 : molette du pupitre
		// livre de recettes vanilla retiré (EMI le remplace) : son bouton se posait sur les gravures de l'inventaire et des fours
		net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(fr.chatmort.airain.gui.SansLivreRecettes::avant);
		net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(fr.chatmort.airain.gui.SansLivreRecettes::apres);
		bus.addListener(fr.chatmort.airain.gardien.Loupe::touches);
		bus.addListener(fr.chatmort.airain.reliure.LectureClient::touches);
		net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(fr.chatmort.airain.reliure.LectureClient::tick);
		net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(fr.chatmort.airain.reliure.Onglets::rendu);
		net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(fr.chatmort.airain.reliure.Onglets::clic);
		net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(fr.chatmort.airain.gardien.Loupe::tick);
		// 2.0 : poses du corps pendant les capacités (remplacent la rotation du tourbillon)
		net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(net.neoforged.bus.api.EventPriority.LOWEST, fr.chatmort.airain.effets.GestesClient::avant);
		net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(fr.chatmort.airain.effets.GestesClient::apres);
		net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(fr.chatmort.airain.effets.GestesClient::camera);
		net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(fr.chatmort.airain.effets.GestesClient::champ);
		net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(fr.chatmort.airain.gardien.Loupe::champ);
		// 1.69.1 : plaque d'information et marque de la loupe
		net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(fr.chatmort.airain.gardien.Loupe::plaque);
		net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(fr.chatmort.airain.gardien.Loupe::clic);
		// 1.69.1 : cordeau de maçon, aperçu en fil d'airain et barre d'action
		net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(fr.chatmort.airain.fonderie.CordeauClient::rendu);
		net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(fr.chatmort.airain.fonderie.CordeauClient::tick);
		net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(fr.chatmort.airain.fonderie.CordeauClient::clicGauche);   // 1.69.6 : clic gauche = annuler
		// 1.69.9 : carton de motif (molette, aperçu, taille de la sélection)
		net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(fr.chatmort.airain.fonderie.MotifClient::molette);
		net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(fr.chatmort.airain.fonderie.MotifClient::tick);
		net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(fr.chatmort.airain.fonderie.MotifClient::rendu);
		// 1.55 : hologramme du haut-fourneau
		net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(fr.chatmort.airain.fonderie.HologrammeRendu::rendu);
		bus.addListener((EntityRenderersEvent.RegisterLayerDefinitions e) ->
			{ e.registerLayerDefinition(fr.chatmort.airain.gardien.CouronneModele.COUCHE, fr.chatmort.airain.gardien.CouronneModele::creer);
			  e.registerLayerDefinition(fr.chatmort.airain.gardien.CouronneModele.COUCHE_CASQUE, fr.chatmort.airain.gardien.CouronneModele::creerCasque);
			  e.registerLayerDefinition(fr.chatmort.airain.gardien.ModulesCouche.COUCHE, fr.chatmort.airain.gardien.ModulesCouche::creer);
			  e.registerLayerDefinition(fr.chatmort.airain.gardien.EliteCouche.COUCHE, fr.chatmort.airain.gardien.EliteCouche::creer);
			  e.registerLayerDefinition(fr.chatmort.airain.armure.DiademeModele.COUCHE, fr.chatmort.airain.armure.DiademeModele::creer);
			  for (int i = 0; i < 3; i++) { final int k = i; e.registerLayerDefinition(fr.chatmort.airain.armure.CoiffesModele.COUCHES[k], () -> fr.chatmort.airain.armure.CoiffesModele.creer(k)); }
			  e.registerLayerDefinition(fr.chatmort.airain.armure.CoiffesModele.HALO, fr.chatmort.airain.armure.CoiffesModele::creerHalo);
			  for (int i = 0; i < 4; i++) { final int k = i; e.registerLayerDefinition(fr.chatmort.airain.armure.ArcaniqueModele.COUCHES[k], () -> fr.chatmort.airain.armure.ArcaniqueModele.creer(k)); }
			  for (int i = 0; i < 4; i++) { final int k = i; e.registerLayerDefinition(fr.chatmort.airain.armure.ImperialeModele.COUCHES[k], () -> fr.chatmort.airain.armure.ImperialeModele.creer(k)); }
			  for (int i = 0; i < 6; i++) { final int k = i; e.registerLayerDefinition(fr.chatmort.airain.armure.ReliefModele.COUCHES[k], () -> fr.chatmort.airain.armure.ReliefModele.creer(k)); } });
		bus.addListener((net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent e) ->
			{ e.registerFluidType(new net.neoforged.neoforge.client.extensions.common.IClientFluidTypeExtensions() {   // l'Écho liquide : source d'Ars teintée
				  final net.minecraft.resources.ResourceLocation t = net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("ars_nouveau", "block/source_still");
				  @Override public net.minecraft.resources.ResourceLocation getStillTexture() { return t; }
				  @Override public net.minecraft.resources.ResourceLocation getFlowingTexture() { return t; }
				  @Override public int getTintColor() { return 0xFFB98AFF; }
			  }, fr.chatmort.airain.fusion.EchoLiquide.TYPE.get());
			  e.registerFluidType(new net.neoforged.neoforge.client.extensions.common.IClientFluidTypeExtensions() {   // l'airain en fusion
				  @Override public net.minecraft.resources.ResourceLocation getStillTexture() { return net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("airain", "block/molten_airain_still"); }
				  @Override public net.minecraft.resources.ResourceLocation getFlowingTexture() { return net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("airain", "block/molten_airain_flow"); }
			  }, fr.chatmort.airain.fonderie.MetalAirain.TYPE.get());
			  e.registerFluidType(new net.neoforged.neoforge.client.extensions.common.IClientFluidTypeExtensions() {   // l'huile (1.92, ex-KubeJS)
				  @Override public net.minecraft.resources.ResourceLocation getStillTexture() { return net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("kubejs", "block/huile_still"); }
				  @Override public net.minecraft.resources.ResourceLocation getFlowingTexture() { return net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("kubejs", "block/huile_flow"); }
				  @Override public int getTintColor() { return 0xFF7A5226; }
			  }, fr.chatmort.airain.pack.ObjetsPack.HUILE_TYPE.get());
			  e.registerItem(fr.chatmort.airain.gardien.CouronneModele.EXTENSION, AirainMod.COURONNE.get());
			  e.registerItem(fr.chatmort.airain.gardien.CouronneModele.EXTENSION_CASQUE, AirainMod.CASQUE_COURONNE.get(), AirainMod.CASQUE_COURONNE_SACREE.get());
			  e.registerItem(fr.chatmort.airain.armure.ImperialeModele.extension(0), AirainMod.CASQUE_IMPERIAL.get());
			  e.registerItem(fr.chatmort.airain.armure.DiademeModele.EXTENSION, AirainMod.DIADEME.get());
			  e.registerItem(fr.chatmort.airain.armure.CoiffesModele.extension(0), AirainMod.CASQUE_DIADEME.get());
			  for (var it : net.minecraft.core.registries.BuiltInRegistries.ITEM)          // 2.0 : vue à la 1re personne des gestes
				  if (it instanceof fr.chatmort.airain.armure.ArmeItem || it instanceof fr.chatmort.airain.armure.SceptreItem) e.registerItem(fr.chatmort.airain.effets.GestesClient.MAIN, it);
			  e.registerItem(fr.chatmort.airain.armure.CoiffesModele.extension(1), AirainMod.CASQUE_RUNIQUE.get());
			  e.registerItem(fr.chatmort.airain.armure.CoiffesModele.extension(2), AirainMod.CASQUE_ARCANIQUE.get());
			  e.registerItem(fr.chatmort.airain.armure.ArcaniqueModele.extension(1), AirainMod.PLASTRON_ARCANIQUE.get());
			  e.registerItem(fr.chatmort.airain.armure.ArcaniqueModele.extension(2), AirainMod.JAMBIERES_ARCANIQUES.get());
			  e.registerItem(fr.chatmort.airain.armure.ArcaniqueModele.extension(3), AirainMod.BOTTES_ARCANIQUES.get());
			  e.registerItem(fr.chatmort.airain.armure.ImperialeModele.extension(1), AirainMod.PLASTRON_IMPERIAL.get());
			  e.registerItem(fr.chatmort.airain.armure.ImperialeModele.extension(2), AirainMod.JAMBIERES_IMPERIALES.get());
			  e.registerItem(fr.chatmort.airain.armure.ImperialeModele.extension(3), AirainMod.BOTTES_IMPERIALES.get()); 
			  e.registerItem(fr.chatmort.airain.armure.ReliefModele.extension(0), AirainMod.PLASTRON_SACRE.get());
			  e.registerItem(fr.chatmort.airain.armure.ReliefModele.extension(1), AirainMod.JAMBIERES_SACREES.get());
			  e.registerItem(fr.chatmort.airain.armure.ReliefModele.extension(2), AirainMod.BOTTES_SACREES.get());
			  e.registerItem(fr.chatmort.airain.armure.ReliefModele.extension(3), AirainMod.PLASTRON_RUNIQUE.get());
			  e.registerItem(fr.chatmort.airain.armure.ReliefModele.extension(4), AirainMod.JAMBIERES_RUNIQUES.get());
			  e.registerItem(fr.chatmort.airain.armure.ReliefModele.extension(5), AirainMod.BOTTES_RUNIQUES.get()); });
		bus.addListener((EntityRenderersEvent.AddLayers e) -> {
			for (var m : e.getSkins())
				if (e.getSkin(m) instanceof net.minecraft.client.renderer.entity.player.PlayerRenderer r)
					r.addLayer(new fr.chatmort.airain.armure.CoiffesHalo(r, e.getEntityModels()));
		});
		bus.addListener((net.neoforged.neoforge.client.event.RegisterGuiLayersEvent e) -> e.registerAboveAll(
			net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(AirainMod.ID, "fondation"), fr.chatmort.airain.fondation.HudFondation::rendre));
		bus.addListener((net.neoforged.neoforge.client.event.RegisterGuiLayersEvent e) -> e.registerAboveAll(
			net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(AirainMod.ID, "socle"), fr.chatmort.airain.trophee.HudSocle::rendre));
	}

	private void rendus(EntityRenderersEvent.RegisterRenderers event) {
		event.registerBlockEntityRenderer(AirainMod.BANC_BE.get(), BancEntretienRenderer::new);
		// 1.60 : tableau émaillé (cadre, émail, texte, barres)
		event.registerBlockEntityRenderer(fr.chatmort.airain.affichage.Email.BE.get(), fr.chatmort.airain.affichage.EmailRendu::new);
		// 1.62 : stock et étiquette des casiers du rayonnage
		event.registerBlockEntityRenderer(fr.chatmort.airain.stockage.Rayonnage.BE.get(), fr.chatmort.airain.stockage.CasierRendu::new);
		// 1.63 : vantail du portail coulissant
		event.registerBlockEntityRenderer(fr.chatmort.airain.fonderie.Cloisons.PORTAIL_BE.get(), fr.chatmort.airain.fonderie.CloisonsRendu::new);
		// l'arbre qui sort de la face avant, et la pièce qui tourne (pales de la turbine, engrenage du sourcelink)
		event.registerBlockEntityRenderer(AirainMod.TURBINE_ECHO_BE.get(), c -> new fr.chatmort.airain.fusion.RotorRenderer<>(c, AirainPartials.ROTOR_TURBINE, false));   // pales à plat dans la cheminée
		event.registerBlockEntityRenderer(AirainMod.CONDENSEUR_BE.get(), fr.chatmort.airain.fusion.CondenseurRenderer::new);   // le liquide à sa vraie hauteur
		event.registerBlockEntityRenderer(AirainMod.SOURCELINK_MECA_BE.get(), c -> new fr.chatmort.airain.fusion.RotorRenderer<>(c, AirainPartials.ROTOR_SOURCELINK, false));
		event.registerBlockEntityRenderer(AirainMod.DESENCH_BE.get(), DesenchanteurRenderer::new);
		event.registerBlockEntityRenderer(AirainMod.TABLE_BE.get(), fr.chatmort.airain.enchant.TableEmpireRenderer::new);
		event.registerBlockEntityRenderer(AirainMod.SOCLE_BE.get(), fr.chatmort.airain.trophee.SocleRenderer::new);
		event.registerBlockEntityRenderer(AirainMod.FONDATION_BE.get(), fr.chatmort.airain.fondation.EtendardRenderer::new);
		event.registerBlockEntityRenderer(AirainMod.BALISE_BE.get(), fr.chatmort.airain.balise.BaliseRenderer::new);
		// pièces d'atelier : aiguille du manomètre, réflecteur du gyrophare, flèches et textes des bornes
		event.registerBlockEntityRenderer(fr.chatmort.airain.atelier.Atelier.MANOMETRE_BE.get(), fr.chatmort.airain.atelier.AtelierRendus.ManometreRendu::new);
		event.registerBlockEntityRenderer(fr.chatmort.airain.atelier.Atelier.GYROPHARE_BE.get(), fr.chatmort.airain.atelier.AtelierRendus.GyrophareRendu::new);
		event.registerBlockEntityRenderer(fr.chatmort.airain.atelier.Atelier.BORNE_BE.get(), fr.chatmort.airain.atelier.AtelierRendus.BorneRendu::new);
		// mécanismes : segments des passerelles mobiles, arbre du treuil et cabine du monte-charge en mouvement
		event.registerBlockEntityRenderer(fr.chatmort.airain.fonderie.Passerelles.MOBILE_BE.get(), fr.chatmort.airain.fonderie.MecaRendus.Mobile::new);
		event.registerBlockEntityRenderer(fr.chatmort.airain.fonderie.MonteCharge.TREUIL_BE.get(), fr.chatmort.airain.fonderie.MecaRendus.Treuil::new);
		// mécanique impériale : volant de l'allégeur, pistons et manomètre du surcompresseur
		event.registerBlockEntityRenderer(fr.chatmort.airain.fonderie.Mecanique.ALLEGEUR_BE.get(), fr.chatmort.airain.fonderie.MecaRendus.Allegeur::new);
		event.registerBlockEntityRenderer(fr.chatmort.airain.fonderie.Mecanique.SURCOMP_BE.get(), fr.chatmort.airain.fonderie.MecaRendus.Surcompresseur::new);
		// 1.58 : téléphérique (gare, têtes de pylône : câbles ; nacelle) et laminoir
		event.registerBlockEntityRenderer(fr.chatmort.airain.fonderie.Telepherique.GARE_BE.get(), fr.chatmort.airain.fonderie.TelepheriqueRendus.GareRendu::new);
		// 1.69.1 : projecteur de chantier (demi-arbre sans Flywheel)
		event.registerBlockEntityRenderer(fr.chatmort.airain.fonderie.Projecteur.BE_TYPE.get(), fr.chatmort.airain.fonderie.ProjecteurRendu::new);
		// 1.69.3 : relais cinétique (demi-arbre dans le creux de la cage)
		event.registerBlockEntityRenderer(fr.chatmort.airain.fonderie.Relais.BE_TYPE.get(), fr.chatmort.airain.fonderie.RelaisRendu::new);
		event.registerBlockEntityRenderer(fr.chatmort.airain.fonderie.Mobilier.ETAGERE_BE.get(), fr.chatmort.airain.fonderie.EtagereRendu::new);   // 1.71 : objets posés sur l'étagère
		event.registerBlockEntityRenderer(fr.chatmort.airain.fonderie.GrandVitrail.BE_TYPE.get(), fr.chatmort.airain.fonderie.VitrailRendu::new);   // 1.73 : grands vitraux
		// 1.74 : salle de contrôle
		event.registerBlockEntityRenderer(fr.chatmort.airain.fonderie.Controle.PUPITRE_BE.get(), fr.chatmort.airain.fonderie.ControleRendu.Pupitre::new);
		event.registerBlockEntityRenderer(fr.chatmort.airain.fonderie.Controle.RECEPTEUR_BE.get(), fr.chatmort.airain.fonderie.ControleRendu.Recepteur::new);
		event.registerBlockEntityRenderer(fr.chatmort.airain.fonderie.Controle.PANNEAU_BE.get(), fr.chatmort.airain.fonderie.ControleRendu.Panneau::new);
		// 1.76 : aiguilles de l'horloge de gare, globe du voyant, plaque de dédicace
		event.registerBlockEntityRenderer(fr.chatmort.airain.fonderie.Horloge.BE_TYPE.get(), fr.chatmort.airain.fonderie.HorlogeRendu::new);
		event.registerBlockEntityRenderer(fr.chatmort.airain.fonderie.Voyant.BE_TYPE.get(), fr.chatmort.airain.fonderie.VoyantRendu::new);
		event.registerBlockEntityRenderer(fr.chatmort.airain.fonderie.Plaque.BE_TYPE.get(), fr.chatmort.airain.fonderie.PlaqueRendu::new);
		event.registerBlockEntityRenderer(fr.chatmort.airain.fonderie.Compteur.BE_TYPE.get(), fr.chatmort.airain.fonderie.CompteurRendu::new);   // 1.77
		event.registerBlockEntityRenderer(fr.chatmort.airain.fonderie.Telepherique.TETE_BE.get(), fr.chatmort.airain.fonderie.TelepheriqueRendus.TeteRendu::new);
		event.registerBlockEntityRenderer(fr.chatmort.airain.fonderie.Telepherique.LAMINOIR_BE.get(), fr.chatmort.airain.fonderie.TelepheriqueRendus.LaminoirRendu::new);
		event.registerBlockEntityRenderer(fr.chatmort.airain.fonderie.Fontaine.BE_TYPE.get(), fr.chatmort.airain.fonderie.FontaineRendu::new);
		event.registerEntityRenderer(fr.chatmort.airain.fonderie.Telepherique.NACELLE.get(), fr.chatmort.airain.fonderie.TelepheriqueRendus.NacelleRendu::new);
		event.registerEntityRenderer(AirainMod.GARDIEN.get(), fr.chatmort.airain.gardien.GardienRenderer::new);
		event.registerEntityRenderer(AirainMod.ASSISE.get(), net.minecraft.client.renderer.entity.NoopRenderer::new);
		event.registerEntityRenderer(AirainMod.CAISSE.get(), fr.chatmort.airain.borne.CaisseRenderer::new);
	}

	private void setup(FMLClientSetupEvent event) {
		// 1.64 : scènes Ponder du mod (touche W au survol des objets)
		net.createmod.ponder.foundation.PonderIndex.addPlugin(new fr.chatmort.airain.ponder.PonderAirain());
		// couronne et casque couronné sacrés : icône noire et or
		event.enqueueWork(() -> {
			var prop = net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("airain", "sacree");
			for (var it : new net.minecraft.world.item.Item[] {AirainMod.COURONNE.get(), AirainMod.CASQUE_COURONNE.get()})
				net.minecraft.client.renderer.item.ItemProperties.register(it, prop, (s, l, e, n) -> fr.chatmort.airain.Sacre.sacree(s) ? 1f : 0f);
		});
		// 1.69 : marteau-pilon, tête en airain rouge impérial en mode 5 × 5
		event.enqueueWork(() -> net.minecraft.client.renderer.item.ItemProperties.register(fr.chatmort.airain.fonderie.MarteauPilon.MARTEAU.get(),
			net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("airain", "mode"), (s, l, e, n) -> fr.chatmort.airain.fonderie.MarteauPilon.cinq(s) ? 1f : 0f));
		// 1.69.9 : carton de motif, icône imprimée une fois le motif enregistré
		event.enqueueWork(() -> net.minecraft.client.renderer.item.ItemProperties.register(fr.chatmort.airain.fonderie.Motif.CARTON.get(),
			net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("airain", "enregistre"), (s, l, e, n) -> fr.chatmort.airain.fonderie.Motif.enregistre(s) ? 1f : 0f));
		// Gardien des Cieux : rendu translucide pour que la lumière traverse les vitraux de ses ailes
		event.enqueueWork(() -> net.minecraft.client.renderer.entity.EnderDragonRenderer.RENDER_TYPE =
			net.minecraft.client.renderer.RenderType.entityTranslucent(
				net.minecraft.resources.ResourceLocation.withDefaultNamespace("textures/entity/enderdragon/dragon.png")));
		// Avec Flywheel, le rouage (celui de la meule de Create) est une instance ;
		// le rendu classique reste actif pour la meule en pierre, la jauge et les objets.
		SimpleBlockEntityVisualizer.builder(AirainMod.BANC_BE.get())
			.factory(SingleAxisRotatingVisual.of(AllPartialModels.MILLSTONE_COG))
			.skipVanillaRender(be -> false)
			.apply();
		SimpleBlockEntityVisualizer.builder(AirainMod.TURBINE_ECHO_BE.get())
			.factory(com.simibubi.create.content.kinetics.base.OrientedRotatingVisual.of(AllPartialModels.SHAFT_HALF)).skipVanillaRender(be -> false).apply();
		SimpleBlockEntityVisualizer.builder(AirainMod.SOURCELINK_MECA_BE.get())
			.factory(com.simibubi.create.content.kinetics.base.OrientedRotatingVisual.of(AllPartialModels.SHAFT_HALF)).skipVanillaRender(be -> false).apply();
		// treuil du monte-charge : l'arbre de Create qui le traverse (avec Flywheel)
		SimpleBlockEntityVisualizer.builder(fr.chatmort.airain.fonderie.MonteCharge.TREUIL_BE.get())
			.factory(com.simibubi.create.content.kinetics.base.SingleAxisRotatingVisual::shaft).skipVanillaRender(be -> false).apply();
		SimpleBlockEntityVisualizer.builder(fr.chatmort.airain.fonderie.Mecanique.ALLEGEUR_BE.get())
			.factory(com.simibubi.create.content.kinetics.base.SingleAxisRotatingVisual::shaft).skipVanillaRender(be -> false).apply();
		// 1.69.1 : demi-arbre du projecteur de chantier (avec Flywheel)
		fr.chatmort.airain.fonderie.ProjecteurRendu.visuel();
		fr.chatmort.airain.fonderie.RelaisRendu.visuel();   // 1.69.3
		SimpleBlockEntityVisualizer.builder(AirainMod.DESENCH_BE.get())
			.factory(SingleAxisRotatingVisual.of(AllPartialModels.MILLSTONE_COG))
			.skipVanillaRender(be -> false)
			.apply();
	}

	private void ecrans(RegisterMenuScreensEvent event) {
		event.register(AirainMod.TABLE_MENU.get(), TableEmpireScreen::new);
		event.register(AirainMod.BANC_MENU.get(), fr.chatmort.airain.banc.BancScreen::new);
		event.register(fr.chatmort.airain.fonderie.Carreleur.MENU.get(), fr.chatmort.airain.fonderie.CarreleurScreen::new);   // 1.70 : table du carreleur
		event.register(fr.chatmort.airain.fonderie.Mobilier.ARMOIRE_MENU.get(), fr.chatmort.airain.fonderie.ArmoireScreen::new);   // 1.71.1 : armoire impériale
		event.register(fr.chatmort.airain.fonderie.GrandVitrail.MENU.get(), fr.chatmort.airain.fonderie.VitrierScreen::new);   // 1.73 : table du vitrier
		event.register(AirainMod.RELIURE_MENU.get(), fr.chatmort.airain.reliure.ReliureMenuScreen::new);
		event.register(fr.chatmort.airain.atelier.Atelier.ETABLI_MENU.get(), fr.chatmort.airain.atelier.EtabliScreen::new);   // établi d'atelier
	}
}
