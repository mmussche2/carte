import { HttpClient } from '@angular/common/http';
import {
  ChangeDetectionStrategy,
  Component,
  ElementRef,
  OnDestroy,
  afterNextRender,
  inject,
  signal,
  viewChild,
} from '@angular/core';
import { defaults as defaultControls, ScaleLine } from 'ol/control';
import Feature, { FeatureLike } from 'ol/Feature';
import GeoJSON from 'ol/format/GeoJSON';
import Map from 'ol/Map';
import { fromLonLat } from 'ol/proj';
import TileLayer from 'ol/layer/Tile';
import VectorLayer from 'ol/layer/Vector';
import OSM from 'ol/source/OSM';
import VectorSource from 'ol/source/Vector';
import { Fill, Stroke, Style } from 'ol/style';
import View from 'ol/View';
import { API_URL } from '../api';
import { CirconscriptionDetailComponent } from '../circonscription-detail/circonscription-detail';
import { CirconscriptionProps, Controverse } from '../models';

const FALLBACK_COLOR = '#9e9e9e';

@Component({
  selector: 'app-map',
  imports: [CirconscriptionDetailComponent],
  templateUrl: './map.html',
  styleUrl: './map.css',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class MapComponent implements OnDestroy {
  private readonly http = inject(HttpClient);
  private readonly mapEl = viewChild.required<ElementRef<HTMLDivElement>>('map');

  protected readonly status = signal($localize`:@@map.status.chargement:Chargement des circonscriptions…`);
  protected readonly selected = signal<CirconscriptionProps | null>(null);

  private map?: Map;
  private selectedFeature?: FeatureLike;
  private readonly source = new VectorSource();
  private layer?: VectorLayer<VectorSource>;

  constructor() {
    afterNextRender(() => {
      this.initMap();
      this.load();
    });
  }

  protected zoomBy(delta: number): void {
    const view = this.map?.getView();
    if (view) {
      view.animate({ zoom: (view.getZoom() ?? 0) + delta, duration: 200 });
    }
  }

  /** Controverse créée : l'ajoute au député affiché (panneau + contour rouge de la carte). */
  protected onControverseAdded(created: Controverse): void {
    const c = this.selected();
    if (c?.depute) {
      const controverses = [...c.depute.controverses, created].sort((a, b) => a.date.localeCompare(b.date));
      const depute = { ...c.depute, controverses };
      this.selected.set({ ...c, depute });
      (this.selectedFeature as Feature | undefined)?.set('depute', depute);
    }
  }

  protected deselect(): void {
    this.selectedFeature = undefined;
    this.selected.set(null);
    this.layer?.changed();
  }

  ngOnDestroy(): void {
    this.map?.setTarget(undefined);
  }

  /** Recharge les circonscriptions (ex. après la validation d'une casserole) en conservant la sélection. */
  reload(): void {
    this.load();
  }

  private load(): void {
    this.http.get(`${API_URL}/circonscriptions`).subscribe({
      next: (data) => {
        const features = new GeoJSON().readFeatures(data, {
          dataProjection: 'EPSG:4326',
          featureProjection: 'EPSG:3857',
        });
        this.source.clear();
        this.source.addFeatures(features);
        this.restoreSelection(features);
        this.status.set(
          $localize`:@@map.status.charge:${features.length}:count: circonscriptions — cliquez pour voir le député`,
        );
      },
      error: () =>
        this.status.set($localize`:@@map.status.erreur:API injoignable (le back tourne-t-il sur :8080 ?)`),
    });
  }

  private restoreSelection(features: Feature[]): void {
    const previous = this.selected();
    if (!previous) return;
    const same = features.find(
      (f) =>
        f.get('codeCirconscription') === previous.codeCirconscription &&
        f.get('codeDepartement') === previous.codeDepartement,
    );
    if (!same) {
      this.deselect();
      return;
    }
    this.selectedFeature = same;
    const { geometry, ...props } = same.getProperties();
    this.selected.set(props as CirconscriptionProps);
  }

  /** Couleur du groupe ; contour rouge épais si le député a des controverses documentées. */
  private style = (feature: FeatureLike): Style => {
    const depute = (feature.get('depute') as CirconscriptionProps['depute']) ?? null;
    const color = depute?.couleur ?? FALLBACK_COLOR;
    const flagged = (depute?.controverses.length ?? 0) > 0;
    const isSelected = feature === this.selectedFeature;
    return new Style({
      fill: new Fill({ color: `${color}${isSelected ? 'cc' : '73'}` }),
      stroke: new Stroke({
        color: isSelected ? '#000' : flagged ? '#d32f2f' : '#ffffff',
        width: isSelected ? 3 : flagged ? 2.5 : 0.6,
      }),
      zIndex: isSelected ? 2 : flagged ? 1 : 0,
    });
  };

  private initMap(): void {
    this.layer = new VectorLayer({ source: this.source, style: this.style });
    this.map = new Map({
      target: this.mapEl().nativeElement,
      layers: [new TileLayer({ source: new OSM() }), this.layer],
      view: new View({ center: fromLonLat([2.3522, 46.6]), zoom: 6 }),
      controls: defaultControls({ zoom: false }).extend([new ScaleLine()]),
    });

    this.map.on('singleclick', (evt) => {
      const feature = this.map?.forEachFeatureAtPixel(evt.pixel, (f) => f, { layerFilter: (l) => l === this.layer });
      if (!feature) {
        this.deselect();
        return;
      }
      this.selectedFeature = feature;
      const { geometry, ...props } = feature.getProperties();
      this.selected.set(props as CirconscriptionProps);
      this.layer?.changed();
    });
  }
}
