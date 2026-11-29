import uuid

import django.db.models.deletion
from django.conf import settings
from django.db import migrations, models


class Migration(migrations.Migration):

    dependencies = [
        migrations.swappable_dependency(settings.AUTH_USER_MODEL),
        ('monitoreo', '0006_inicio_sesion_movil'),
    ]

    operations = [
        migrations.AddField(
            model_name='parcela',
            name='creada_por',
            field=models.ForeignKey(blank=True, null=True, on_delete=django.db.models.deletion.SET_NULL, related_name='parcelas_creadas', to=settings.AUTH_USER_MODEL),
        ),
        migrations.CreateModel(
            name='BloqueoAcceso',
            fields=[
                ('id', models.CharField(default=uuid.uuid4, editable=False, max_length=100, primary_key=True, serialize=False)),
                ('usuario', models.CharField(max_length=150, unique=True)),
                ('fallos', models.PositiveIntegerField(default=0)),
                ('ultimo_fallo', models.DateTimeField(blank=True, null=True)),
                ('bloqueado_hasta', models.DateTimeField(blank=True, null=True)),
                ('ip', models.CharField(blank=True, default='', max_length=45)),
            ],
            options={
                'ordering': ['-ultimo_fallo'],
            },
        ),
    ]
