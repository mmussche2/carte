# Image d'exécution : le build Angular est produit par le pipeline (job ng-build) puis copié ici.
FROM nginx:alpine
COPY nginx.conf /etc/nginx/conf.d/default.conf
COPY dist/carte/browser /usr/share/nginx/html
EXPOSE 80
