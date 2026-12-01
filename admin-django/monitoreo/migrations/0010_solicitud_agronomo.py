import uuid

import django.db.models.deletion
import django.utils.timezone
from django.conf import settings
from django.db import migrations, models


class Migration(migrations.Migration):

    dependencies = [
        migrations.swappable_dependency(settings.AUTH_USER_MODEL),
        ('monitoreo', '0009_comunicados'),
    ]

    operations = [
        migrations.CreateModel(
            name='SolicitudAgronomo',
            fields=[
                ('id', models.CharField(default=uuid.uuid4, editable=False, max_length=100, primary_key=True, serialize=False)),
                ('cip', models.CharField(max_length=8, unique=True)),
                ('especialidad', models.CharField(blank=True, default='', max_length=120)),
                ('constancia', models.FileField(max_length=255, upload_to='constancias/%Y/%m/')),
                ('estado', models.CharField(choices=[('PENDIENTE', 'Pendiente'), ('APROBADA', 'Aprobada'), ('RECHAZADA', 'Rechazada')], default='PENDIENTE', max_length=10)),
                ('motivo_rechazo', models.CharField(blank=True, default='', max_length=300)),
                ('creada', models.DateTimeField(default=django.utils.timezone.now)),
                ('revisada', models.DateTimeField(blank=True, null=True)),
                ('usuario', models.OneToOneField(on_delete=django.db.models.deletion.CASCADE, related_name='solicitud_agronomo', to=settings.AUTH_USER_MODEL)),
                ('revisado_por', models.ForeignKey(blank=True, null=True, on_delete=django.db.models.deletion.SET_NULL, related_name='solicitudes_revisadas', to=settings.AUTH_USER_MODEL)),
            ],
            options={
                'ordering': ['creada'],
            },
        ),
    ]
